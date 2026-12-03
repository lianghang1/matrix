package com.sfi.matrix.app.support.dto;

import javax.validation.constraints.NotBlank;
import java.util.Map;

/**
 * 任务配置保存请求。
 *
 * @author lianghang
 */
public class JobSaveRequest {

    @NotBlank(message = "jobKey 不能为空")
    private String jobKey;

    /** cron 表达式；为空表示不改（保留代码默认） */
    private String cron;

    private Boolean enabled;

    /** 参数 JSON 对象（键值对）；框架注入 JobContext */
    private Map<String, String> params;

    private String description;

    public String getJobKey() {
        return jobKey;
    }

    public void setJobKey(String jobKey) {
        this.jobKey = jobKey;
    }

    public String getCron() {
        return cron;
    }

    public void setCron(String cron) {
        this.cron = cron;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public Map<String, String> getParams() {
        return params;
    }

    public void setParams(Map<String, String> params) {
        this.params = params;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
