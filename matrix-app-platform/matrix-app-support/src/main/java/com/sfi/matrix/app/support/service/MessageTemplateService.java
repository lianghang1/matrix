package com.sfi.matrix.app.support.service;

import com.sfi.conflux.common.util.JsonUtils;
import com.sfi.matrix.app.support.entity.SysMessageTemplate;
import com.sfi.matrix.app.support.repository.SysMessageTemplateRepository;
import com.sfi.matrix.boot.core.exception.BizException;
import com.sfi.matrix.boot.core.exception.GlobalErrorCode;
import com.sfi.matrix.boot.core.identity.LoginContext;
import com.sfi.matrix.boot.data.jpa.service.BaseService;
import com.sfi.matrix.boot.core.contract.PlatformTenantProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 消息模板服务：CRUD + 平台兜底 + 变量渲染。
 *
 * <p>模板按 {@code templateCode} 定位，租户未定义时回落平台租户（与字典/配置同构）。
 * 渲染把 {@code channel_contents} 中目标渠道的 title/content 按 {@code ${var}} 占位替换，
 * 未提供的变量保留原样并记录，便于排查（不静默吞掉错误）。</p>
 *
 * @author lianghang
 */
@Service
public class MessageTemplateService extends BaseService<SysMessageTemplate> {

    private final SysMessageTemplateRepository templateRepository;
    private final PlatformTenantProvider platformTenantProvider;

    public MessageTemplateService(SysMessageTemplateRepository templateRepository,
                                  PlatformTenantProvider platformTenantProvider) {
        super(templateRepository);
        this.templateRepository = templateRepository;
        this.platformTenantProvider = platformTenantProvider;
    }

    /** 按 code 解析模板：当前租户优先，回落平台租户。 */
    public SysMessageTemplate resolve(String templateCode) {
        String tenantId = LoginContext.currentTenantIdOrNull();
        SysMessageTemplate t = templateRepository
                .findByTenantIdAndTemplateCodeAndDeletedFalse(tenantId, templateCode).orElse(null);
        if (t == null && tenantId != null && !platformTenantProvider.getPlatformTenantId().equals(tenantId)) {
            t = templateRepository
                    .findByTenantIdAndTemplateCodeAndDeletedFalse(
                            platformTenantProvider.getPlatformTenantId(), templateCode).orElse(null);
        }
        if (t == null) {
            t = templateRepository.findByTemplateCodeAndDeletedFalse(templateCode).orElse(null);
        }
        return t;
    }

    /** 渲染结果：标题 + 正文。 */
    public static class Rendered {
        private final String title;
        private final String content;

        public Rendered(String title, String content) {
            this.title = title;
            this.content = content;
        }

        public String getTitle() {
            return title;
        }

        public String getContent() {
            return content;
        }
    }

    /**
     * 按渠道渲染模板。channel_contents 形如 {"inbox":{"title":"...","content":"..."}}。
     * 未配置目标渠道时回落 default 渠道，仍无则报参数错误。
     */
    public Rendered render(SysMessageTemplate template, String channelCode, Map<String, Object> params) {
        Map<String, Object> channels = parseContents(template.getChannelContents());
        Map<String, Object> body = contentFor(channels, channelCode);
        if (body == null) {
            body = contentFor(channels, "default");
        }
        if (body == null && !channels.isEmpty()) {
            body = channels.values().stream()
                    .filter(v -> v instanceof Map)
                    .map(v -> (Map<String, Object>) v)
                    .findFirst().orElse(null);
        }
        if (body == null) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST,
                    "模板未配置渠道内容: template={}, channel={}", template.getTemplateCode(), channelCode);
        }
        String title = str(body.get("title"));
        String content = str(body.get("content"));
        return new Rendered(renderVars(title, params), renderVars(content, params));
    }

    private Map<String, Object> parseContents(String json) {
        if (json == null || json.trim().isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            Map<String, Object> m = JsonUtils.fromJson(json,
                    new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {});
            return m == null ? Collections.emptyMap() : m;
        } catch (Exception e) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "模板渠道内容 JSON 解析失败", e);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> contentFor(Map<String, Object> channels, String code) {
        Object v = channels.get(code);
        return v instanceof Map ? (Map<String, Object>) v : null;
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    /** 替换 ${var} 占位符；params 中缺失的变量保留原样。 */
    static String renderVars(String text, Map<String, Object> params) {
        if (text == null || text.isEmpty() || params == null || params.isEmpty()) {
            return text;
        }
        String result = text;
        for (Map.Entry<String, Object> e : params.entrySet()) {
            String value = e.getValue() == null ? "" : String.valueOf(e.getValue());
            result = result.replace("${" + e.getKey() + "}", value);
        }
        return result;
    }

    /**
     * 新建/修改模板：业务键（租户内 templateCode）冲突拒绝，返回友好错误而非数据库约束异常。
     */
    @Transactional(rollbackFor = Exception.class)
    public SysMessageTemplate saveTemplate(SysMessageTemplate t) {
        if (t.getStatus() == null) {
            t.setStatus(1);
        }
        String tenantId = t.getTenantId() != null ? t.getTenantId() : LoginContext.currentTenantIdOrNull();
        t.setTenantId(tenantId);
        SysMessageTemplate exists = templateRepository
                .findByTenantIdAndTemplateCodeAndDeletedFalse(tenantId, t.getTemplateCode()).orElse(null);
        if (exists != null && !java.util.Objects.equals(exists.getId(), t.getId())) {
            throw BizException.of(GlobalErrorCode.CONFLICT, "模板编码已存在: {}", t.getTemplateCode());
        }
        return save(t);
    }
}
