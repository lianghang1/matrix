package com.sfi.matrix.app.support.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import java.util.List;
import java.util.Map;

/**
 * 手动发送消息请求（管理端触发）。
 *
 * @author lianghang
 */
public class MessageSendRequest {

    @NotBlank(message = "模板编码不能为空")
    private String templateCode;

    private Map<String, Object> params;

    @NotEmpty(message = "接收人不能为空")
    private List<String> recipients;

    /** 渠道列表，为空用模板默认渠道 */
    private List<String> channels;
    /** 业务流水号，为空自动生成 */
    private String bizId;
    /** conflux-notify 配置标识 */
    private String configId;

    public String getTemplateCode() { return templateCode; }
    public void setTemplateCode(String v) { this.templateCode = v; }
    public Map<String, Object> getParams() { return params; }
    public void setParams(Map<String, Object> v) { this.params = v; }
    public List<String> getRecipients() { return recipients; }
    public void setRecipients(List<String> v) { this.recipients = v; }
    public List<String> getChannels() { return channels; }
    public void setChannels(List<String> v) { this.channels = v; }
    public String getBizId() { return bizId; }
    public void setBizId(String v) { this.bizId = v; }
    public String getConfigId() { return configId; }
    public void setConfigId(String v) { this.configId = v; }
}
