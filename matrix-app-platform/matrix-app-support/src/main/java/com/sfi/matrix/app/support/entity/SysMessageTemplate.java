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

/**
 * 消息模板：统一消息中心的模板定义，一个模板可覆盖多渠道内容。
 *
 * <p>业务方按 {@code templateCode + 参数} 生成消息，模板决定各渠道的标题/正文与变量占位符。
 * {@code channelContents} 为 JSON：key=渠道编码（inbox/wechat_work/feishu/sms…），
 * value={title,content}；渲染时按目标渠道取对应内容做变量替换。</p>
 *
 * <p>平台租户兜底：租户未定义该 code 时回落平台模板（与字典/配置同构）。</p>
 *
 * @author lianghang
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "sys_message_template")
@Filter(name = JpaTenantFilterAspect.FILTER_NAME, condition = "tenant_id = :tenantId")
@Filter(name = JpaDeletedFilterAspect.FILTER_NAME, condition = "deleted = false")
public class SysMessageTemplate extends BaseEntity {

    @Column(name = "tenant_id")
    private String tenantId;

    /** 模板编码，业务方引用；租户内唯一 */
    @Column(name = "template_code")
    private String templateCode;

    /** 模板名称 */
    @Column(name = "template_name")
    private String templateName;

    /** 模板类型/业务分类，如 business/audit/alert */
    @Column(name = "template_type")
    private String templateType;

    /** 渠道内容 JSON：{channelCode: {title, content}}，变量用 ${var} 占位 */
    @Column(name = "channel_contents")
    private String channelContents;

    /** 变量说明 JSON：{var: "说明"}，供前端参数提示与渲染前校验 */
    @Column(name = "variables")
    private String variables;

    /** 默认渠道编码（业务方未指定时使用） */
    @Column(name = "default_channel")
    private String defaultChannel;

    /** 1启用 0停用 */
    @Column(name = "status")
    private Integer status = 1;

    @Column(name = "remark")
    private String remark;

    @Column(name = "deleted")
    private Boolean deleted = Boolean.FALSE;
}
