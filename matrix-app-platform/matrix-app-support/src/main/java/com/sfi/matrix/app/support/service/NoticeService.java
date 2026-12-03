package com.sfi.matrix.app.support.service;

import com.sfi.conflux.common.util.JsonUtils;
import com.sfi.matrix.app.support.dto.NoticePublishRequest;
import com.sfi.matrix.app.support.dto.NoticeVO;
import com.sfi.matrix.app.support.entity.SysMessage;
import com.sfi.matrix.app.support.repository.SysMessageRepository;
import com.sfi.matrix.app.support.repository.SysUserMessageRepository;
import com.sfi.matrix.boot.core.contract.NoticeRecipientProvider;
import com.sfi.matrix.boot.core.exception.BizException;
import com.sfi.matrix.boot.core.exception.GlobalErrorCode;
import com.sfi.matrix.boot.core.identity.LoginContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 通知公告服务：复用消息中心两张表，不新建 sys_notice。
 *
 * <p>一条公告对应一个 bizId，每个接收人一条 sys_message（bizType=NOTICE、channel=inbox），
 * 由现有 {@code MessageSendJob} 扫描 PENDING 驱动站内信出口写 sys_user_message（category=NOTICE），
 * 状态回写与重试完全复用消息中心。撤回改 publish_status 并逻辑删除用户站内信；置顶批量回写；
 * 已读回执直接用 sys_user_message.read_flag 统计。接收人范围解析经 core SPI 交给 iam 实现。</p>
 *
 * @author lianghang
 */
@Service
public class NoticeService {

    private static final Logger log = LoggerFactory.getLogger(NoticeService.class);

    /** 公告分类：写进 sys_message.biz_type 与 sys_user_message.category */
    public static final String BIZ_TYPE_NOTICE = "NOTICE";
    public static final String CHANNEL_INBOX = "inbox";
    public static final String STATUS_PUBLISHED = "PUBLISHED";
    public static final String STATUS_WITHDRAWN = "WITHDRAWN";

    private final SysMessageRepository messageRepository;
    private final SysUserMessageRepository userMessageRepository;
    private final ObjectProvider<NoticeRecipientProvider> recipientProvider;

    public NoticeService(SysMessageRepository messageRepository,
                         SysUserMessageRepository userMessageRepository,
                         ObjectProvider<NoticeRecipientProvider> recipientProvider) {
        this.messageRepository = messageRepository;
        this.userMessageRepository = userMessageRepository;
        this.recipientProvider = recipientProvider;
    }

    /** 发布公告：解析接收人 → 逐人落 sys_message(PENDING) → 由 job 驱动发送。返回入队条数。 */
    @Transactional(rollbackFor = Exception.class)
    public int publish(NoticePublishRequest req) {
        List<String> recipients = resolveRecipients(req);
        if (recipients.isEmpty()) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "未解析到任何接收人，请检查公告范围");
        }
        String bizId = "NOTICE-" + UUID.randomUUID().toString().replace("-", "");
        String tenantId = LoginContext.currentTenantIdOrNull();
        String publisher = LoginContext.currentAccountIdOrNull() == null
                ? null : String.valueOf(LoginContext.currentAccountIdOrNull());
        String scopeValue = req.getScopeValue() == null || req.getScopeValue().isEmpty()
                ? null : JsonUtils.toJson(req.getScopeValue());
        LocalDateTime publishTime = req.getPublishTime() == null ? LocalDateTime.now() : req.getPublishTime();
        boolean top = req.getTopFlag() != null && req.getTopFlag();

        List<SysMessage> rows = new ArrayList<>(recipients.size());
        for (String recipient : recipients) {
            if (recipient == null || recipient.isEmpty()) {
                continue;
            }
            SysMessage m = new SysMessage();
            m.setTenantId(tenantId);
            m.setBizId(bizId);
            m.setBizType(BIZ_TYPE_NOTICE);
            m.setTemplateCode("NOTICE");
            m.setChannelCode(CHANNEL_INBOX);
            m.setRecipient(recipient);
            m.setTitle(req.getTitle());
            m.setContent(req.getContent());
            m.setParams(scopeValue);
            m.setScopeType(req.getScopeType());
            m.setScopeValue(scopeValue);
            m.setTopFlag(top);
            m.setPublishStatus(STATUS_PUBLISHED);
            m.setPublishTime(publishTime);
            m.setPublisher(publisher);
            m.setStatus("PENDING");
            m.setRetryCount(0);
            m.setMaxRetry(3);
            rows.add(m);
        }
        messageRepository.saveAll(rows);
        log.info("[notice] 公告已发布: bizId={} recipients={} scope={}", bizId, rows.size(), req.getScopeType());
        return rows.size();
    }

    /** 公告列表：按 bizId 聚合，置顶优先+发布倒序 */
    public List<NoticeVO> list() {
        List<SysMessage> rows = messageRepository.findByBizTypeAndDeletedFalseOrderByIdDesc(BIZ_TYPE_NOTICE);
        Map<String, NoticeVO> grouped = new LinkedHashMap<>();
        for (SysMessage m : rows) {
            NoticeVO vo = grouped.get(m.getBizId());
            if (vo == null) {
                vo = new NoticeVO();
                vo.setBizId(m.getBizId());
                vo.setTitle(m.getTitle());
                vo.setContent(m.getContent());
                vo.setScopeType(m.getScopeType());
                vo.setScopeValue(m.getScopeValue());
                vo.setTopFlag(m.getTopFlag());
                vo.setPublishStatus(m.getPublishStatus());
                vo.setPublishTime(m.getPublishTime());
                vo.setPublisher(m.getPublisher());
                vo.setCreateTime(m.getCreateTime());
                vo.setReceiverCount(userMessageRepository.countReceiverByBizId(m.getBizId()));
                vo.setReadCount(userMessageRepository.countReadByBizId(m.getBizId()));
                grouped.put(m.getBizId(), vo);
            }
        }
        List<NoticeVO> result = new ArrayList<>(grouped.values());
        result.sort((a, b) -> {
            int topCmp = Boolean.compare(
                    b.getTopFlag() != null && b.getTopFlag(),
                    a.getTopFlag() != null && a.getTopFlag());
            if (topCmp != 0) {
                return topCmp;
            }
            if (b.getPublishTime() == null) {
                return -1;
            }
            if (a.getPublishTime() == null) {
                return 1;
            }
            return b.getPublishTime().compareTo(a.getPublishTime());
        });
        return result;
    }

    /** 撤回公告：隐藏用户端 + 改发布状态 */
    @Transactional(rollbackFor = Exception.class)
    public int withdraw(String bizId) {
        int n = messageRepository.updatePublishStatus(bizId, STATUS_WITHDRAWN);
        if (n == 0) {
            throw BizException.of(GlobalErrorCode.NOT_FOUND, "公告不存在: {}", bizId);
        }
        userMessageRepository.withdrawUserMessages(bizId);
        log.info("[notice] 公告已撤回: bizId={}", bizId);
        return n;
    }

    /** 置顶/取消置顶：批量回写 sys_message + sys_user_message */
    @Transactional(rollbackFor = Exception.class)
    public int top(String bizId, boolean top) {
        int n = messageRepository.updateTopFlag(bizId, top);
        if (n == 0) {
            throw BizException.of(GlobalErrorCode.NOT_FOUND, "公告不存在: {}", bizId);
        }
        userMessageRepository.updateUserMessageTopFlag(bizId, top);
        return n;
    }

    /** 删除公告：逻辑删除 sys_message + sys_user_message */
    @Transactional(rollbackFor = Exception.class)
    public int delete(String bizId) {
        List<SysMessage> rows = messageRepository.findByBizIdAndBizTypeAndDeletedFalse(bizId, BIZ_TYPE_NOTICE);
        if (rows.isEmpty()) {
            throw BizException.of(GlobalErrorCode.NOT_FOUND, "公告不存在: {}", bizId);
        }
        for (SysMessage m : rows) {
            m.setDeleted(Boolean.TRUE);
        }
        messageRepository.saveAll(rows);
        return rows.size();
    }

    /** 当前账号的公告列表（供"公告"Tab 用） */
    public List<com.sfi.matrix.app.support.entity.SysUserMessage> listMineNotices() {
        Long accountId = LoginContext.currentAccountIdOrNull();
        if (accountId == null) {
            return Collections.emptyList();
        }
        return userMessageRepository
                .findByAccountIdAndCategoryAndDeletedFalseOrderByTopFlagDescIdDesc(
                        String.valueOf(accountId), BIZ_TYPE_NOTICE);
    }

    // ---------- 内部 ----------

    private List<String> resolveRecipients(NoticePublishRequest req) {
        String scopeType = req.getScopeType();
        if ("SPECIFIED".equalsIgnoreCase(scopeType)) {
            List<String> values = req.getScopeValue() == null ? Collections.emptyList() : req.getScopeValue();
            return values.stream().filter(v -> v != null && !v.isEmpty()).distinct().collect(Collectors.toList());
        }
        NoticeRecipientProvider provider = recipientProvider.getIfAvailable();
        if (provider == null) {
            throw BizException.of(GlobalErrorCode.SYSTEM_ERROR, "公告接收人解析服务未就绪");
        }
        List<String> resolved = provider.resolveRecipients(scopeType, req.getScopeValue(),
                LoginContext.currentTenantIdOrNull());
        Set<String> distinct = resolved == null ? Collections.emptySet()
                : resolved.stream().filter(v -> v != null && !v.isEmpty())
                        .collect(Collectors.toCollection(java.util.LinkedHashSet::new));
        return new ArrayList<>(distinct);
    }
}
