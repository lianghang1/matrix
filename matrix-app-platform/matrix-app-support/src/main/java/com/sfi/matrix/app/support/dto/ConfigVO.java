package com.sfi.matrix.app.support.dto;

import java.time.LocalDateTime;

/**
 * 系统参数对外视图。
 *
 * <p>是否敏感由 {@link #needEncrypt} 字段表达：{@code true} 时 {@link #configValue} 恒为固定
 * 占位符（不暴露真实值），{@code false} 时为明文字符串。消费方只需读 needEncrypt 即可判断
 * configValue 是否为真实值，不依赖字段类型。</p>
 *
 * @author lianghang
 */
public class ConfigVO {

    private Long id;
    private String tenantId;
    private String configGroup;
    private String configKey;
    /** needEncrypt=true 时为固定占位符（非真实值）；false 时为明文 */
    private String configValue;
    private String valueType;
    private Boolean needEncrypt;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private String createBy;
    private String updateBy;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getConfigGroup() { return configGroup; }
    public void setConfigGroup(String configGroup) { this.configGroup = configGroup; }
    public String getConfigKey() { return configKey; }
    public void setConfigKey(String configKey) { this.configKey = configKey; }
    public String getConfigValue() { return configValue; }
    public void setConfigValue(String configValue) { this.configValue = configValue; }
    public String getValueType() { return valueType; }
    public void setValueType(String valueType) { this.valueType = valueType; }
    public Boolean getNeedEncrypt() { return needEncrypt; }
    public void setNeedEncrypt(Boolean needEncrypt) { this.needEncrypt = needEncrypt; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }
    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }
}
