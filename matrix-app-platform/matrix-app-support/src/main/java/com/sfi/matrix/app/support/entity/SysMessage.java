package com.sfi.matrix.app.support.entity;

import com.sfi.matrix.boot.data.jpa.entity.BaseEntity;
import com.sfi.matrix.boot.data.jpa.logicdelete.JpaDeletedFilterAspect;
import com.sfi.matrix.boot.data.tenant.aspect.JpaTenantFilterAspect;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.hibernate.annotations.Filter;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.time.LocalDateTime;

/**
 * 统一消息记录：消息中心的"待发队列 + 发送台账"。
 *
 * <p>链路：业务方指定模板+参数 → 渲染后落本表（status=待发）→ 发送驱动任务扫描待发记录
 * → 站内信出口写 sys_user_message / 第三方出口走 conflux-notify NotificationGateway
 * → 回写状态与重试次数。一个接收人一条记录，便于独立重试与状态追踪。</p>
 *
 * <p>状态机：PENDING(待发) → SENDING(发送中) → SUCCESS(成功) / FAILED(失败，可重试)。
 * bizId 用于幂等：同一 bizId + 渠道 + 接收人不重复入队。</p>
 *
 * @author lianghang
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "sys_message")
@Filter(name = JpaTenantFilterAspect.FILTER_NAME, condition = "tenant_id = :tenantId")
@Filter(name = JpaDeletedFilterAspect.FILTER_NAME, condition = "deleted = false")
public class SysMessage extends BaseEntity {

    @Column(name = "tenant_id")
    private String tenantId;

    /** 业务流水号（幂等键，业务方生成） */
    @Column(name = "biz_id")
    private String bizId;

    /** 来源模板编码 */
    @Column(name = "template_code")
    private String templateCode;

    /** 目标渠道编码：inbox(站内信) / wechat_work / feishu / sms … */
    @Column(name = "channel_code")
    private String channelCode;

    /** conflux-notify 配置标识（第三方渠道用，站内信为空） */
    @Column(name = "config_id")
    private String configId;

    /** 接收人（站内信为 accountId；第三方为手机号/openId 等） */
    @Column(name = "recipient")
    private String recipient;

    /** 接收人展示名（有则填，便于台账阅读） */
    @Column(name = "recipient_name")
    private String recipientName;

    /** 渲染后标题 */
    @Column(name = "title")
    private String title;

    /** 渲染后正文（CLOB） */
    @Column(name = "content")
    private String content;

    /** 渲染参数快照 JSON（便于排查与重发） */
    @Column(name = "params")
    private String params;

    /** 状态：PENDING/SENDING/SUCCESS/FAILED */
    @Column(name = "status")
    private String status;

    /** 已重试次数 */
    @Column(name = "retry_count")
    private Integer retryCount = 0;

    /** 最大重试次数 */
    @Column(name = "max_retry")
    private Integer maxRetry = 3;

    /** 下次可发送时间（失败退避用） */
    @Column(name = "next_send_time")
    private LocalDateTime nextSendTime;

    /** 发送成功时间 */
    @Column(name = "sent_time")
    private LocalDateTime sentTime;

    /** 最近失败原因 */
    @Column(name = "fail_reason")
    private String failReason;

    // ===== 通知公告扩展（bizType=NOTICE 时生效）=====
    /** MESSAGE 普通消息 / NOTICE 公告 */
    @Column(name = "biz_type")
    private String bizType = "MESSAGE";

    /** 公告范围：ALL / ROLE / DEPT / SPECIFIED */
    @Column(name = "scope_type")
    private String scopeType;

    /** 公告范围值：角色/部门 ID 列表 JSON */
    @Column(name = "scope_value")
    private String scopeValue;

    /** 公告置顶 */
    @Column(name = "top_flag")
    private Boolean topFlag = Boolean.FALSE;

    /** 公告发布状态：PUBLISHED / WITHDRAWN */
    @Column(name = "publish_status")
    private String publishStatus;

    @Column(name = "publish_time")
    private java.time.LocalDateTime publishTime;

    /** 发布人 accountId */
    @Column(name = "publisher")
    private String publisher;

    @Column(name = "deleted")
    private Boolean deleted = Boolean.FALSE;
}
