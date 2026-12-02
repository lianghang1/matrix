package com.sfi.matrix.app.support.config;

import com.sfi.matrix.app.support.dto.ConfigCreateRequest;
import com.sfi.matrix.app.support.service.ConfigService;
import com.sfi.matrix.boot.core.contract.PlatformTenantProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 文件系统配置初始化（幂等）。
 *
 * <p>文件上传门禁 {@code FileTypeGuard} 采用 fail-closed：读取 config 表
 * {@code group=matrix.file / key=config} 的 MIME→后缀白名单，配置缺失时任何上传都会被拒（6002）。
 * 该配置此前只在使用说明里描述，没有任何初始化代码播种，导致"上传文件一点保存就失败"。
 * 这里在启动时幂等补齐平台租户下的默认白名单，数据库删除重建后同样自动生效。</p>
 *
 * <p>已存在配置时不覆盖——运维可通过「参数配置」页面按需调整白名单。</p>
 *
 * @author lianghang
 */
@Slf4j
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class FileConfigInitializer implements ApplicationRunner {

    /** 与 FileConfigInfoProvider 保持一致的分组与键（文件类型白名单） */
    private static final String CONFIG_GROUP = "matrix.file";
    private static final String CONFIG_KEY = "config";

    /** 与 DbFileConfigProvider 一致的前缀（文件存储渠道：group=conflux.file.{configId}, key=channelCode） */
    private static final String STORAGE_GROUP_PREFIX = "conflux.file.";
    private static final String STORAGE_CONFIG_ID = "local";
    private static final String STORAGE_CHANNEL_CODE = "local";

    /**
     * 本地存储根目录，部署时须配置为 nginx 可见路径并以 / 结尾
     * （如 1Panel：宿主机 /opt/1panel/www/matrix-files/ == 容器 /www/matrix-files/，
     * 通过 --matrix.file.local-base-path= 显式覆盖，与 nginx alias 保持一致）。
     */
    @Value("${matrix.file.local-base-path:/opt/matrix/file-storage/}")
    private String localBasePath;

    /** 本地存储对外访问域名，留空则走相对路径 */
    @Value("${matrix.file.local-domain:}")
    private String localDomain;

    /** 默认白名单：Tika 检测的真实 MIME -> 允许后缀（均小写），Java 8 兼容的字符串拼接 */
    private static final String DEFAULT_CONFIG_JSON =
            "{" +
            "\"defaultConfigId\":\"local\"," +
            "\"defaultChannelCode\":\"local\"," +
            "\"allowedModules\":[\"portal\"]," +
            "\"defaultAcl\":\"private\"," +
            "\"localAccessMode\":\"nginx\"," +
            "\"nginxInternalPrefix\":\"/__self_internal__/\"," +
            "\"presignSeconds\":1800," +
            "\"allowed\":[" +
            "{\"mime\":\"image/jpeg\",\"exts\":[\"jpg\",\"jpeg\"]}," +
            "{\"mime\":\"image/png\",\"exts\":[\"png\"]}," +
            "{\"mime\":\"image/gif\",\"exts\":[\"gif\"]}," +
            "{\"mime\":\"image/webp\",\"exts\":[\"webp\"]}," +
            "{\"mime\":\"image/bmp\",\"exts\":[\"bmp\"]}," +
            "{\"mime\":\"image/svg+xml\",\"exts\":[\"svg\"]}," +
            "{\"mime\":\"application/pdf\",\"exts\":[\"pdf\"]}," +
            "{\"mime\":\"text/plain\",\"exts\":[\"txt\",\"text\",\"log\",\"csv\"]}," +
            "{\"mime\":\"text/csv\",\"exts\":[\"csv\"]}," +
            "{\"mime\":\"text/html\",\"exts\":[\"html\",\"htm\"]}," +
            "{\"mime\":\"application/json\",\"exts\":[\"json\"]}," +
            "{\"mime\":\"application/msword\",\"exts\":[\"doc\"]}," +
            "{\"mime\":\"application/vnd.openxmlformats-officedocument.wordprocessingml.document\",\"exts\":[\"docx\"]}," +
            "{\"mime\":\"application/vnd.ms-excel\",\"exts\":[\"xls\"]}," +
            "{\"mime\":\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet\",\"exts\":[\"xlsx\"]}," +
            "{\"mime\":\"application/vnd.ms-powerpoint\",\"exts\":[\"ppt\"]}," +
            "{\"mime\":\"application/vnd.openxmlformats-officedocument.presentationml.presentation\",\"exts\":[\"pptx\"]}," +
            "{\"mime\":\"application/zip\",\"exts\":[\"zip\"]}," +
            "{\"mime\":\"application/x-7z-compressed\",\"exts\":[\"7z\"]}," +
            "{\"mime\":\"application/gzip\",\"exts\":[\"gz\"]}," +
            "{\"mime\":\"application/octet-stream\",\"exts\":[\"bin\",\"dat\"]}" +
            "]}";

    private final ConfigService configService;
    private final PlatformTenantProvider platformTenantProvider;

    public FileConfigInitializer(ConfigService configService,
                                 PlatformTenantProvider platformTenantProvider) {
        this.configService = configService;
        this.platformTenantProvider = platformTenantProvider;
    }

    @Override
    public void run(ApplicationArguments args) {
        // @Order(LOWEST_PRECEDENCE) 保证在 PlatformInitializer 之后执行，平台租户此时已建好
        String platformTenantId = platformTenantProvider.getPlatformTenantId();

        // ① 文件类型白名单（FileTypeGuard 用）
        seedIfAbsent(platformTenantId, CONFIG_GROUP, CONFIG_KEY, DEFAULT_CONFIG_JSON,
                "JSON", "文件上传类型白名单（系统默认，可按需调整）");

        // ② 本地存储渠道配置（DbFileConfigProvider / conflux 文件网关用）
        //    attr 键对齐官方 LocalConfig 字段：basePath / domain
        //    basePath 必须以 / 结尾：conflux local-plus 直接拼 basePath + objectKey，
        //    少了尾斜杠会拼成 /opt/matrix/file-storagedefault/xxx（目录名被粘连），
        //    导致文件落到错误目录、nginx internal location 找不到文件而 404。
        String normalizedBasePath = normalizeBasePath(localBasePath);
        String storageJson = "{\"basePath\":\"" + escapeJson(normalizedBasePath)
                + "\",\"domain\":\"" + escapeJson(localDomain) + "\"}";
        seedIfAbsent(platformTenantId, STORAGE_GROUP_PREFIX + STORAGE_CONFIG_ID,
                STORAGE_CHANNEL_CODE, storageJson, "JSON",
                "本地文件存储渠道（系统默认，可按需调整）");
    }

    /** 幂等播种：平台租户下该配置已存在则不覆盖。 */
    private void seedIfAbsent(String platformTenantId, String group, String key,
                              String value, String valueType, String remark) {
        if (configService.valueEntry(group, key, platformTenantId) != null) {
            return;
        }
        ConfigCreateRequest req = new ConfigCreateRequest();
        req.setTenantId(platformTenantId);
        req.setConfigGroup(group);
        req.setConfigKey(key);
        req.setConfigValue(value);
        req.setValueType(valueType);
        req.setNeedEncrypt(false);
        req.setRemark(remark);
        try {
            configService.create(req);
            log.info("文件配置已初始化: group={} key={} tenant={}", group, key, platformTenantId);
        } catch (Exception e) {
            // 并发启动或已由其他途径写入时冲突，视为已存在，幂等返回
            log.debug("文件配置已存在，跳过初始化: group={} key={} {}", group, key, e.getMessage());
        }
    }

    /** 存储根目录统一补尾斜杠：conflux local-plus 直接拼 basePath + objectKey，缺尾斜杠会粘连目录名。 */
    static String normalizeBasePath(String path) {
        if (path == null || path.isEmpty()) {
            return path;
        }
        return path.endsWith("/") ? path : path + "/";
    }

    /** 简单转义，避免路径/domain 中的反斜杠或引号破坏 JSON */
    private static String escapeJson(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
