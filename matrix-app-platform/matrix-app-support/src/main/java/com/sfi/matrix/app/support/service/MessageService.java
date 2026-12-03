package com.sfi.matrix.app.support.service;

import com.sfi.conflux.common.util.JsonUtils;
import com.sfi.conflux.notify.api.NotificationMessage;
import com.sfi.conflux.notify.api.NotificationSendResult;
import com.sfi.conflux.notify.engine.NotificationGateway;
import com.sfi.matrix.app.support.entity.SysMessage;
import com.sfi.matrix.app.support.entity.SysMessageTemplate;
import com.sfi.matrix.app.support.entity.SysUserMessage;
import com.sfi.matrix.app.support.repository.SysMessageRepository;
import com.sfi.matrix.app.support.repository.SysUserMessageRepository;
import com.sfi.matrix.boot.core.event.EventOps;
import com.sfi.matrix.boot.core.exception.BizException;
import com.sfi.matrix.boot.core.exception.GlobalErrorCode;
import com.sfi.matrix.boot.core.identity.LoginContext;
import com.sfi.matrix.boot.data.jpa.service.BaseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 消息中心核心服务：统一编排（模板渲染 → 入队 → 驱动发送 → 状态回写）。
 *
 * <p>链路严格按设计：业务方指定模板+参数+接收人 → 渲染后写 {@link SysMessage}（PENDING）
 * → 发送任务扫描待发并 CAS 领取 → 站内信出口写 {@link SysUserMessage} / 第三方出口走
 * {@link NotificationGateway} → 回写 SUCCESS 或 FAILED（失败退避重试）。站内信与第三方
 * 在统一消息记录层汇合，状态、重试、台账一致。</p>
 *
 * <p>幂等：同一 bizId+渠道+接收人不重复入队。事务边界：入队在调用方事务内，
 * 需要"先落库再发消息"的业务用 {@link EventOps#publishAfterCommit(Object)} 间接触发。</p>
 *
 * @author lianghang
 */
@Service
public class MessageService extends BaseService<SysMessage> {

    private static final Logger log = LoggerFactory.getLogger(MessageService.class);

    private final SysMessageRepository messageRepository;
    private final SysUserMessageRepository userMessageRepository;
    private final MessageTemplateService templateService;
    private final ThirdPartyMessageFactory messageFactory;
    private final NotificationGateway notificationGateway;

    public MessageService(SysMessageRepository messageRepository,
                          SysUserMessageRepository userMessageRepository,
                          MessageTemplateService templateService,
                          ThirdPartyMessageFactory messageFactory,
                          NotificationGateway notificationGateway) {
        super(messageRepository);
        this.messageRepository = messageRepository;
        this.userMessageRepository = userMessageRepository;
        this.templateService = templateService;
        this.messageFactory = messageFactory;
        this.notificationGateway = notificationGateway;
    }

    /** 统一发送请求：业务方入参。 */
    public static class SendRequest {
        private String templateCode;
        private Map<String, Object> params = new LinkedHashMap<>();
        /** 接收人列表：站内信为 accountId，第三方为手机号/openId 等 */
        private List<String> recipients = new ArrayList<>();
        /** 渠道列表：为空则用模板默认渠道 */
        private List<String> channels = new ArrayList<>();
        /** 业务流水号：为空则自动生成（此时不做幂等去重） */
        private String bizId;
        /** conflux-notify 配置标识：第三方渠道用 */
        private String configId;
        /** 接收人展示名（可选） */
        private String recipientName;
        /** 最大重试次数 */
        private Integer maxRetry;

        public String getTemplateCode() { return templateCode; }
        public SendRequest setTemplateCode(String v) { this.templateCode = v; return this; }
        public Map<String, Object> getParams() { return params; }
        public SendRequest setParams(Map<String, Object> v) { this.params = v == null ? new LinkedHashMap<>() : v; return this; }
        public List<String> getRecipients() { return recipients; }
        public SendRequest setRecipients(List<String> v) { this.recipients = v == null ? new ArrayList<>() : v; return this; }
        public List<String> getChannels() { return channels; }
        public SendRequest setChannels(List<String> v) { this.channels = v == null ? new ArrayList<>() : v; return this; }
        public String getBizId() { return bizId; }
        public SendRequest setBizId(String v) { this.bizId = v; return this; }
        public String getConfigId() { return configId; }
        public SendRequest setConfigId(String v) { this.configId = v; return this; }
        public String getRecipientName() { return recipientName; }
        public SendRequest setRecipientName(String v) { this.recipientName = v; return this; }
        public Integer getMaxRetry() { return maxRetry; }
        public SendRequest setMaxRetry(Integer v) { this.maxRetry = v; return this; }
    }

    /**
     * 入队：渲染模板，为每个 渠道×接收人 生成一条待发消息。幂等按 bizId+渠道+接收人。
     *
     * @return 实际入队条数
     */
    @Transactional(rollbackFor = Exception.class)
    public int enqueue(SendRequest req) {
        if (req.getTemplateCode() == null || req.getTemplateCode().isEmpty()) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "模板编码不能为空");
        }
        if (req.getRecipients() == null || req.getRecipients().isEmpty()) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "接收人不能为空");
        }
        SysMessageTemplate template = templateService.resolve(req.getTemplateCode());
        if (template == null || (template.getStatus() != null && template.getStatus() != 1)) {
            throw BizException.of(GlobalErrorCode.NOT_FOUND, "消息模板不存在或已停用: {}", req.getTemplateCode());
        }
        List<String> channels = req.getChannels() == null || req.getChannels().isEmpty()
                ? Collections.singletonList(template.getDefaultChannel()) : req.getChannels();
        if (channels.isEmpty() || channels.get(0) == null || channels.get(0).isEmpty()) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "渠道不能为空（模板也未配置默认渠道）");
        }
        String bizId = req.getBizId() == null || req.getBizId().isEmpty()
                ? "MSG-" + UUID.randomUUID().toString().replace("-", "") : req.getBizId();
        String tenantId = LoginContext.currentTenantIdOrNull();
        String paramsJson = JsonUtils.toJson(req.getParams());
        int count = 0;
        for (String channel : channels) {
            MessageTemplateService.Rendered rendered = templateService.render(template, channel, req.getParams());
            for (String recipient : req.getRecipients()) {
                if (recipient == null || recipient.isEmpty()) {
                    continue;
                }
                // 幂等：显式 bizId 时去重
                if (messageRepository.findByBizIdAndChannelCodeAndRecipientAndDeletedFalse(bizId, channel, recipient).isPresent()) {
                    continue;
                }
                SysMessage m = new SysMessage();
                m.setTenantId(tenantId);
                m.setBizId(bizId);
                m.setTemplateCode(req.getTemplateCode());
                m.setChannelCode(channel);
                m.setConfigId(req.getConfigId());
                m.setRecipient(recipient);
                m.setRecipientName(req.getRecipientName());
                m.setTitle(rendered.getTitle());
                m.setContent(rendered.getContent());
                m.setParams(paramsJson);
                m.setStatus("PENDING");
                m.setRetryCount(0);
                m.setMaxRetry(req.getMaxRetry() == null ? 3 : req.getMaxRetry());
                messageRepository.save(m);
                count++;
            }
        }
        return count;
    }

    /** 便捷入口：单接收人单渠道。 */
    public int send(String templateCode, Map<String, Object> params, String recipient, String channel, String bizId) {
        SendRequest req = new SendRequest().setTemplateCode(templateCode).setParams(params)
                .setRecipients(Collections.singletonList(recipient))
                .setBizId(bizId);
        if (channel != null && !channel.isEmpty()) {
            req.setChannels(Collections.singletonList(channel));
        }
        return enqueue(req);
    }

    /**
     * 驱动发送：扫描待发记录，逐条 CAS 领取后发送并回写。由 {@code MessageSendJob} 调用。
     *
     * @return 本次处理条数（成功+失败，不含跳过）
     */
    public int processPending(int limit) {
        List<SysMessage> candidates = messageRepository.findByStatusAndDeletedFalseOrderByIdAsc("PENDING");
        LocalDateTime now = LocalDateTime.now();
        int processed = 0;
        for (SysMessage m : candidates) {
            if (processed >= limit) {
                break;
            }
            // 退避时间未到，跳过
            if (m.getNextSendTime() != null && m.getNextSendTime().isAfter(now)) {
                continue;
            }
            // CAS 领取：PENDING → SENDING，多实例下只有一方成功
            int claimed = messageRepository.claim(m.getId(), now);
            if (claimed == 0) {
                continue;
            }
            processed++;
            try {
                dispatch(m);
                m.setStatus("SUCCESS");
                m.setSentTime(LocalDateTime.now());
                m.setFailReason(null);
                log.info("[message] 发送成功: id={} channel={} recipient={}", m.getId(), m.getChannelCode(), m.getRecipient());
            } catch (Exception e) {
                markFailure(m, e);
                log.warn("[message] 发送失败: id={} channel={} recipient={} reason={}",
                        m.getId(), m.getChannelCode(), m.getRecipient(), e.getMessage());
            } finally {
                messageRepository.save(m);
            }
        }
        return processed;
    }

    /** 按渠道分发到对应出口。 */
    private void dispatch(SysMessage m) {
        if (ThirdPartyMessageFactory.CHANNEL_INBOX.equals(m.getChannelCode())) {
            deliverInbox(m);
            return;
        }
        deliverThirdParty(m);
    }

    /** 站内信出口：写用户消息表（本系统自有，不走 conflux-notify）。 */
    private void deliverInbox(SysMessage m) {
        SysUserMessage um = new SysUserMessage();
        um.setTenantId(m.getTenantId());
        um.setAccountId(m.getRecipient());
        um.setTitle(m.getTitle());
        um.setContent(m.getContent());
        // 公告以 bizType 标识分类，普通消息沿用模板编码
        um.setCategory("NOTICE".equals(m.getBizType()) ? "NOTICE" : m.getTemplateCode());
        um.setMessageId(m.getId());
        um.setBizId(m.getBizId());
        um.setReadFlag(Boolean.FALSE);
        um.setTopFlag(m.getTopFlag() != null && m.getTopFlag());
        userMessageRepository.save(um);
    }

    /** 第三方出口：构造渠道消息 → NotificationGateway 发送 → 归一结果。 */
    private void deliverThirdParty(SysMessage m) {
        Map<String, String> params = parseParams(m.getParams());
        NotificationMessage message = messageFactory.build(
                m.getChannelCode(), m.getBizId(), m.getRecipient(), m.getTitle(), m.getContent(), params);
        String configId = m.getConfigId() == null || m.getConfigId().isEmpty() ? "default" : m.getConfigId();
        NotificationSendResult result = notificationGateway.send(configId, message);
        if (result == null || !result.isSuccess()) {
            String error = result == null ? "发送结果为空" : result.getError();
            throw BizException.of(GlobalErrorCode.SYSTEM_ERROR, "第三方渠道发送失败: {}", error);
        }
    }

    private Map<String, String> parseParams(String json) {
        if (json == null || json.isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            Map<String, Object> m = JsonUtils.toMap(json);
            Map<String, String> result = new HashMap<>();
            m.forEach((k, v) -> result.put(k, v == null ? "" : String.valueOf(v)));
            return result;
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    /** 失败处理：未达上限回 PENDING + 退避；达上限置 FAILED。 */
    private void markFailure(SysMessage m, Exception e) {
        int retries = (m.getRetryCount() == null ? 0 : m.getRetryCount()) + 1;
        m.setRetryCount(retries);
        m.setFailReason(truncate(e.getMessage(), 500));
        int max = m.getMaxRetry() == null ? 3 : m.getMaxRetry();
        if (retries >= max) {
            m.setStatus("FAILED");
        } else {
            m.setStatus("PENDING");
            // 指数退避：30s, 60s, 120s …
            long seconds = 30L * (1L << Math.min(retries - 1, 5));
            m.setNextSendTime(LocalDateTime.now().plusSeconds(seconds));
        }
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max);
    }

    /** 手动重发失败消息：重置为 PENDING 并清退避。 */
    @Transactional(rollbackFor = Exception.class)
    public int retry(Long id) {
        SysMessage m = get(id);
        if (m == null) {
            throw BizException.of(GlobalErrorCode.NOT_FOUND, "消息记录不存在");
        }
        m.setStatus("PENDING");
        m.setRetryCount(0);
        m.setNextSendTime(null);
        m.setFailReason(null);
        messageRepository.save(m);
        return 1;
    }
}
