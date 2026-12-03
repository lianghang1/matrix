package com.sfi.matrix.app.support.dto;

import javax.validation.constraints.NotBlank;

/**
 * 消息模板保存请求（新增/修改共用，带 id 即修改）。
 *
 * @author lianghang
 */
public class MessageTemplateSaveRequest {

    private Long id;

    @NotBlank(message = "模板编码不能为空")
    private String templateCode;

    @NotBlank(message = "模板名称不能为空")
    private String templateName;

    private String templateType;
    /** 渠道内容 JSON：{channel:{title,content}} */
    private String channelContents;
    /** 变量说明 JSON */
    private String variables;
    private String defaultChannel;
    private Integer status;
    private String remark;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTemplateCode() { return templateCode; }
    public void setTemplateCode(String v) { this.templateCode = v; }
    public String getTemplateName() { return templateName; }
    public void setTemplateName(String v) { this.templateName = v; }
    public String getTemplateType() { return templateType; }
    public void setTemplateType(String v) { this.templateType = v; }
    public String getChannelContents() { return channelContents; }
    public void setChannelContents(String v) { this.channelContents = v; }
    public String getVariables() { return variables; }
    public void setVariables(String v) { this.variables = v; }
    public String getDefaultChannel() { return defaultChannel; }
    public void setDefaultChannel(String v) { this.defaultChannel = v; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer v) { this.status = v; }
    public String getRemark() { return remark; }
    public void setRemark(String v) { this.remark = v; }
}
