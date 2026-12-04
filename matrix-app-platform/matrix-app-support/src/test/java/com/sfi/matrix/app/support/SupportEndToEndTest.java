package com.sfi.matrix.app.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sfi.conflux.auth.config.AuthConfigProvider;
import com.sfi.conflux.file.config.FileConfigProvider;
import com.sfi.matrix.app.iam.config.IamAutoConfiguration;
import com.sfi.matrix.app.support.config.DbAuthConfigProvider;
import com.sfi.matrix.app.support.config.DbFileConfigProvider;
import com.sfi.matrix.app.support.entity.SysChangeLog;
import com.sfi.matrix.app.support.entity.SysConfig;
import com.sfi.matrix.app.support.repository.SysChangeLogRepository;
import com.sfi.matrix.app.support.repository.SysConfigRepository;
import com.sfi.matrix.app.support.repository.dict.SysDictRepository;
import com.sfi.matrix.app.support.repository.dict.SysDictOptionRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * support 端到端测试：字典类型/选项两张表 CRUD、平台兜底、config value_type、缓存失效。
 *
 * @author lianghang
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SupportEndToEndTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @ComponentScan(basePackages = "com.sfi.matrix.app")
    @EntityScan(basePackages = "com.sfi.matrix.app")
    @EnableJpaRepositories(basePackages = "com.sfi.matrix.app")
    @Import({IamAutoConfiguration.class, SupportAutoConfiguration.class})
    static class TestApp {
    }

    private static Process redis;

    @BeforeAll
    static void startRedis() throws Exception {
        redis = new ProcessBuilder("redis-server", "--port", "6399", "--save", "", "--appendonly", "no").start();
        for (int i = 0; i < 30; i++) {
            try {
                Process p = new ProcessBuilder("redis-cli", "-p", "6399", "ping").start();
                BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
                String line = r.readLine();
                p.waitFor();
                if ("PONG".equals(line)) return;
            } catch (Exception ignored) {
                Thread.sleep(100);
            }
        }
        fail("Redis 启动超时");
    }

    @AfterAll
    static void stopRedis() {
        if (redis != null) redis.destroy();
    }

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired AuthConfigProvider authConfigProvider;
    @Autowired FileConfigProvider fileConfigProvider;
    @Autowired SysDictRepository dictRepository;
    @Autowired SysDictOptionRepository dictOptionRepository;
    @Autowired SysConfigRepository configRepository;
    @Autowired SysChangeLogRepository changeLogRepository;

    private static String adminToken;

    private JsonNode ok(MvcResult result) throws Exception {
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertEquals(0, root.path("code").asInt(), root.toString());
        return root.path("data");
    }

    /** 全局异常恒返回 HTTP 200，失败语义在响应体 code；同时校验 traceId 透出。 */
    private int failCode(MvcResult result, String hint) throws Exception {
        assertEquals(200, result.getResponse().getStatus(), hint + "：HTTP 应恒 200");
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertTrue(root.path("traceId").asText().length() > 0, hint + "：响应应带 traceId");
        return root.path("code").asInt();
    }

    private MvcResult postJson(String url, Object body, String token) throws Exception {
        MockHttpServletRequestBuilder b = post(url).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
        if (token != null) b.header("Authorization", "Bearer " + token);
        return mockMvc.perform(b).andReturn();
    }

    @Test
    @Order(1)
    void login() throws Exception {
        Map<String, String> req = new HashMap<>();
        req.put("authType", "PASSWORD");
        req.put("username", "admin");
        req.put("password", "admin123");
        req.put("tenantCode", "PLATFORM");
        JsonNode data = ok(postJson("/api/auth/login", req, null));
        adminToken = data.path("token").asText();
        assertNotNull(adminToken);
    }

    @Test
    @Order(2)
    void dictCrud() throws Exception {
        Map<String, Object> dict = new HashMap<>();
        dict.put("dictCode", "sys_normal_disable");
        dict.put("dictName", "系统正常/停用");
        dict.put("remark", "通用启停状态");
        JsonNode saved = ok(postJson("/api/dict/save", dict, adminToken));
        assertNotNull(saved.path("id"));
        assertEquals("系统正常/停用", saved.path("dictName").asText());
        assertTrue(dictRepository.count() >= 1);

        // 基类 get 端点：GET /get?id=
        MvcResult got = mockMvc.perform(get("/api/dict/get")
                        .param("id", saved.path("id").asText())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn();
        assertEquals("系统正常/停用", ok(got).path("dictName").asText());

        // 幂等：同编码再保存一次应覆盖，不新增
        long before = dictRepository.count();
        ok(postJson("/api/dict/save", dict, adminToken));
        assertEquals(before, dictRepository.count());

        // 改名冲突：把另一字典的编码改成已存在的编码应被拒绝，不产生重复数据
        Map<String, Object> other = new HashMap<>();
        other.put("dictCode", "sys_user_type");
        other.put("dictName", "用户类型");
        long otherId = ok(postJson("/api/dict/save", other, adminToken)).path("id").asLong();
        Map<String, Object> rename = new HashMap<>();
        rename.put("id", Long.valueOf(otherId));
        rename.put("dictCode", "sys_normal_disable");
        rename.put("dictName", "用户类型");
        assertTrue(failCode(postJson("/api/dict/save", rename, adminToken),
                "改成已存在的字典编码应冲突") != 0);
        assertEquals("sys_user_type", dictRepository.findById(otherId).orElseThrow(() -> new NoSuchElementException()).getDictCode(),
                "冲突后原编码不变，不产生脏数据");
    }

    @Test
    @Order(3)
    void dictOptionCrudAndValues() throws Exception {
        // 先确保字典存在拿到 id（幂等保存）
        Map<String, Object> dict = new HashMap<>();
        dict.put("dictCode", "sys_normal_disable");
        dict.put("dictName", "系统正常/停用");
        long dictId = ok(postJson("/api/dict/save", dict, adminToken)).path("id").asLong();

        Map<String, Object> option = new HashMap<>();
        option.put("dictId", dictId);
        option.put("optionCode", "1");
        option.put("optionLabel", "正常");
        option.put("sortNo", 1);
        JsonNode saved = ok(postJson("/api/dict/option/save", option, adminToken));
        assertTrue(saved.path("id").asLong() > 0);
        assertEquals("正常", saved.path("optionLabel").asText());
        assertTrue(dictOptionRepository.count() >= 1);

        // 基类分页端点 GET /list（返回 PageResult）
        MvcResult page = mockMvc.perform(get("/api/dict/option/list")
                        .param("pageNum", "1").param("pageSize", "10")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn();
        JsonNode pageData = ok(page);
        assertTrue(pageData.has("list") && pageData.path("list").isArray());
        assertTrue(pageData.path("total").asLong() >= 1);

        // 按字典编码取选项（带平台兜底，精简 VO）
        MvcResult list = mockMvc.perform(get("/api/dict/option/values")
                        .param("dictCode", "sys_normal_disable")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn();
        JsonNode items = ok(list);
        assertTrue(items.isArray() && items.size() >= 1);
        assertEquals("1", items.get(0).path("code").asText());
        assertEquals("正常", items.get(0).path("label").asText());
    }

    @Test
    @Order(4)
    void configCrudWithValueTypeAndFallback() throws Exception {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put("configKey", "global.timeout");
        cfg.put("configValue", "100");
        cfg.put("valueType", "INT");
        cfg.put("remark", "全局超时");
        JsonNode saved = ok(postJson("/api/config/create", cfg, adminToken));
        assertNotNull(saved.path("id"));
        assertEquals("INT", saved.path("valueType").asText());
        assertEquals("100", saved.path("configValue").asText(), "非敏感值对外明文");

        // 平台租户取值命中（验证缓存路径）——避让端点 /value
        MvcResult got = mockMvc.perform(get("/api/config/value")
                        .param("configKey", "global.timeout")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn();
        assertEquals("100", ok(got).asText());
        assertTrue(configRepository.count() >= 1);
    }

    @Test
    @Order(5)
    void configListEndpoint() throws Exception {
        MvcResult page = mockMvc.perform(get("/api/config/list")
                        .param("pageNum", "1").param("pageSize", "10")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn();
        JsonNode data = ok(page);
        assertTrue(data.has("list") && data.path("list").isArray());
        assertTrue(data.path("total").asLong() >= 1);
    }

    @Test
    @Order(6)
    void dictValuesBatchEndpoint() throws Exception {
        MvcResult list = mockMvc.perform(get("/api/dict/option/values/batch")
                        .param("dictCodes", "sys_normal_disable,sys_user_type")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn();
        JsonNode data = ok(list);
        assertTrue(data.has("sys_normal_disable") && data.path("sys_normal_disable").isArray());
        assertTrue(data.has("sys_user_type") && data.path("sys_user_type").isArray());
    }

    @Test
    @Order(7)
    void configSensitiveProtection() throws Exception {
        final String plainApiKey = "wechat-api-v3-key-plaintext-123456";
        // 微信支付一组多 key：appId（非敏感）+ apiKey（敏感）
        Map<String, Object> appId = new HashMap<>();
        appId.put("configGroup", "wechat.pay");
        appId.put("configKey", "appId");
        appId.put("configValue", "wx1234567890abcdef");
        ok(postJson("/api/config/create", appId, adminToken));

        Map<String, Object> apiKey = new HashMap<>();
        apiKey.put("configGroup", "wechat.pay");
        apiKey.put("configKey", "apiKey");
        apiKey.put("configValue", plainApiKey);
        apiKey.put("needEncrypt", true);
        JsonNode saved = ok(postJson("/api/config/create", apiKey, adminToken));
        assertTrue(saved.path("needEncrypt").asBoolean(), "needEncrypt 标志应随出口返回");
        // create 出口即遮蔽：configValue 是固定占位符，不是明文
        String masked = saved.path("configValue").asText();
        assertEquals("******", masked, "敏感值出口应为占位符");
        assertNotEquals(plainApiKey, masked, "出口不应为明文");
        String id = saved.path("id").asText();
        String tid = saved.path("tenantId").asText();

        // 1) DB 存明文（不再加密落库）
        String dbRaw = configRepository
                .findByTenantIdAndConfigGroupAndConfigKeyAndDeletedFalse(tid, "wechat.pay", "apiKey")
                .orElseThrow(() -> new NoSuchElementException()).getConfigValue();
        assertEquals(plainApiKey, dbRaw, "DB 应存明文，内部可直接读取");

        // 2) GET /get 详情出口为占位符 + needEncrypt 标志
        MvcResult detail = mockMvc.perform(get("/api/config/get").param("id", id)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn();
        JsonNode detailData = ok(detail);
        assertTrue(detailData.path("needEncrypt").asBoolean());
        assertEquals("******", detailData.path("configValue").asText());

        // 3) GET /list 列表敏感值为占位符
        MvcResult page = mockMvc.perform(get("/api/config/list")
                        .param("pageNum", "1").param("pageSize", "50")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn();
        boolean foundMaskedSecret = false;
        for (JsonNode item : ok(page).path("list")) {
            if ("apiKey".equals(item.path("configKey").asText())) {
                assertTrue(item.path("needEncrypt").asBoolean());
                foundMaskedSecret = "******".equals(item.path("configValue").asText());
            }
        }
        assertTrue(foundMaskedSecret, "列表敏感值应为占位符");

        // 4) /value 与 /values 出口同样遮蔽
        MvcResult got = mockMvc.perform(get("/api/config/value")
                        .param("group", "wechat.pay").param("configKey", "apiKey")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn();
        assertEquals("******", ok(got).asText(), "取值端点敏感值应为占位符");
        MvcResult group = mockMvc.perform(get("/api/config/values")
                        .param("group", "wechat.pay")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn();
        for (JsonNode item : ok(group)) {
            if ("apiKey".equals(item.path("configKey").asText())) {
                assertEquals("******", item.path("configValue").asText());
            }
        }

        // 5) GET /secret 返回明文（独立权限点 + 审计）
        MvcResult secret = mockMvc.perform(get("/api/config/secret").param("id", id)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn();
        assertEquals(plainApiKey, ok(secret).asText(), "/secret 应返回明文");

        // 6) /update 传敏感值应被拒绝，且不改 sensitive
        Map<String, Object> badUpdate = new HashMap<>();
        badUpdate.put("id", Long.valueOf(id));
        badUpdate.put("configValue", "hacked-value");
        assertTrue(failCode(postJson("/api/config/update", badUpdate, adminToken),
                "/update 不得改敏感值") != 0, "敏感值拒绝应返回非零业务码");

        // 7) POST /secret 改值（明文提交），DB 落明文，出口仍占位符
        Map<String, Object> secretReq = new HashMap<>();
        secretReq.put("id", Long.valueOf(id));
        secretReq.put("configValue", "wechat-api-v3-key-updated-654321");
        JsonNode changed = ok(postJson("/api/config/secret", secretReq, adminToken));
        assertEquals("******", changed.path("configValue").asText());
        assertEquals("wechat-api-v3-key-updated-654321", configRepository
                .findByTenantIdAndConfigGroupAndConfigKeyAndDeletedFalse(tid, "wechat.pay", "apiKey")
                .orElseThrow(() -> new NoSuchElementException()).getConfigValue(), "/secret 改值应明文落库");

        // 8) /save 已停用
        Map<String, Object> saveReq = new HashMap<>();
        saveReq.put("configKey", "whatever");
        saveReq.put("configValue", "x");
        assertTrue(failCode(postJson("/api/config/save", saveReq, adminToken),
                "/save 应停用") != 0, "停用接口应返回非零业务码");
    }

    /** conflux 配置源必须由 matrix 的 Db provider 覆盖 starter 默认 yml 实现。 */
    @Test
    @Order(8)
    void confluxProvidersOverrideStarterDefaults() {
        assertInstanceOf(DbAuthConfigProvider.class, authConfigProvider,
                "登录配置源必须是 Db 版，不能是 starter 默认 yml 版");
        assertInstanceOf(DbFileConfigProvider.class, fileConfigProvider,
                "文件配置源必须是 Db 版，不能是 starter 默认 yml 版");
    }

    /** 数据变更痕迹：改 @DataChange 实体 → 异步落痕 → API 列表带字段 diff → 单条详情。 */
    @Test
    @Order(9)
    void configChangeLog() throws Exception {
        changeLogRepository.deleteAll();
        String key = "change.log.e2e." + System.nanoTime();
        SysConfig config = new SysConfig();
        config.setConfigGroup("DEFAULT");
        config.setConfigKey(key);
        config.setConfigValue("v1");
        configRepository.save(config);

        // 专用池异步落库：短轮询等待，最多 3 秒
        java.util.List<SysChangeLog> logs = new java.util.ArrayList<>();
        for (int i = 0; i < 60; i++) {
            logs = changeLogRepository.findAll();
            if (!logs.isEmpty()) {
                break;
            }
            Thread.sleep(50);
        }
        assertFalse(logs.isEmpty(), "@DataChange 实体变更应异步落一条痕迹");
        SysChangeLog log = logs.get(0);
        assertEquals("系统参数", log.getBusinessName());
        assertEquals("sys_config", log.getTableName());
        assertEquals("INSERT", log.getOperateType());
        assertEquals(String.valueOf(config.getId()), log.getRecordId());
        assertNotNull(log.getChanges());
        JsonNode changes = objectMapper.readTree(log.getChanges());
        assertTrue(changes.isArray());
        boolean hasKey = false;
        for (JsonNode node : changes) {
            if ("configKey".equals(node.path("field").asText())) {
                hasKey = true;
                assertEquals(key, node.path("newValue").asText());
            }
        }
        assertTrue(hasKey, "应记录 configKey 字段变更");

        // API 按表名 + 记录 ID 精确查（通路② EQ_ 协议）
        MvcResult list = mockMvc.perform(get("/api/change-log/list")
                        .param("EQ_tableName", "sys_config")
                        .param("EQ_recordId", String.valueOf(config.getId()))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn();
        JsonNode page = ok(list);
        assertEquals(1, page.path("total").asInt());
        JsonNode first = page.path("list").get(0);
        assertEquals("INSERT", first.path("operateType").asText());
        assertTrue(first.path("changes").isArray());

        // 单条详情
        MvcResult detail = mockMvc.perform(get("/api/change-log/" + log.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn();
        assertEquals(log.getId().longValue(), ok(detail).path("id").asLong());

        // 再改一次，验证 /history 的时间线顺序（INSERT 在前、UPDATE 在后）与快照叠加输入
        config.setConfigValue("v2");
        configRepository.save(config);
        for (int i = 0; i < 60; i++) {
            if (changeLogRepository.count() >= 2) {
                break;
            }
            Thread.sleep(50);
        }
        MvcResult history = mockMvc.perform(get("/api/change-log/history")
                        .param("tableName", "sys_config")
                        .param("recordId", String.valueOf(config.getId()))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn();
        JsonNode historyArr = ok(history);
        assertTrue(historyArr.isArray());
        assertEquals(2, historyArr.size(), "同一记录应有 INSERT + UPDATE 两条痕迹");
        assertEquals("INSERT", historyArr.get(0).path("operateType").asText());
        assertEquals("UPDATE", historyArr.get(1).path("operateType").asText());
        boolean hasValueDiff = false;
        for (JsonNode node : historyArr.get(1).path("changes")) {
            if ("configValue".equals(node.path("field").asText())) {
                hasValueDiff = true;
                assertEquals("v2", node.path("newValue").asText());
            }
        }
        assertTrue(hasValueDiff, "UPDATE 痕迹应含 configValue 新值，供快照叠加");
        changeLogRepository.deleteAll();
    }
}
