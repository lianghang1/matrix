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
 * 站内信：站内消息出口的落地表，前端消息铃铛的数据源。
 *
 * <p>与 {@link SysMessage} 的关系：一条 channel=inbox 的 SysMessage 发送成功后，
 * 在消息记录里记 SUCCESS，同时这里生成一条用户可见的站内信。站内信是本系统自己的消息，
 * 不走 conflux-notify（那是第三方渠道网关）。</p>
 *
 * <p>接收人用 accountId（全局账号ID，与审计人字段口径一致），不与 iam 实体外键关联，
 * 遵守 support 不反向依赖 iam 的分层约束。</p>
 *
 * @author lianghang
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "sys_user_message")
@Filter(name = JpaTenantFilterAspect.FILTER_NAME, condition = "tenant_id = :tenantId")
@Filter(name = JpaDeletedFilterAspect.FILTER_NAME, condition = "deleted = false")
public class SysUserMessage extends BaseEntity {

    @Column(name = "tenant_id")
    private String tenantId;

    /** 接收人账号ID（LoginUser.accountId） */
    @Column(name = "account_id")
    private String accountId;

    /** 消息标题 */
    @Column(name = "title")
    private String title;

    /** 消息正文（CLOB） */
    @Column(name = "content")
    private String content;

    /** 消息分类：business/audit/alert/system */
    @Column(name = "category")
    private String category;

    /** 来源消息记录ID（sys_message.id，便于追溯） */
    @Column(name = "message_id")
    private Long messageId;

    /** 关联业务流水号 */
    @Column(name = "biz_id")
    private String bizId;

    /** 是否已读 */
    @Column(name = "read_flag")
    private Boolean readFlag = Boolean.FALSE;

    @Column(name = "read_time")
    private LocalDateTime readTime;

    /** 公告置顶（回写自 sys_message，前端公告 Tab 置顶排序用） */
    @Column(name = "top_flag")
    private Boolean topFlag = Boolean.FALSE;

    @Column(name = "deleted")
    private Boolean deleted = Boolean.FALSE;
}
