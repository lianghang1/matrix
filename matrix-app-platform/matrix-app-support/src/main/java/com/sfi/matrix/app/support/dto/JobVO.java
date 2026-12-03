package com.sfi.matrix.app.support.dto;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 任务管理视图：代码注册表 + sys_job 覆盖值 + 最近执行快照的合并结果。
 *
 * @author lianghang
 */
public class JobVO {

    private String jobKey;
    private String jobName;
    private String className;
    /** 代码注解默认 cron */
    private String codeCron;
    /** 当前生效 cron（表覆盖后） */
    private String cron;
    private Boolean enabled;
    /** 配置来源：CODE（代码默认）/ DB（表覆盖） */
    private String source;
    private Map<String, String> params;
    private String description;
    private LocalDateTime lastRunTime;
    private String lastRunStatus;

    public String getJobKey() {
        return jobKey;
    }

    public void setJobKey(String jobKey) {
        this.jobKey = jobKey;
    }

    public String getJobName() {
        return jobName;
    }

    public void setJobName(String jobName) {
        this.jobName = jobName;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getCodeCron() {
        return codeCron;
    }

    public void setCodeCron(String codeCron) {
        this.codeCron = codeCron;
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

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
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

    public LocalDateTime getLastRunTime() {
        return lastRunTime;
    }

    public void setLastRunTime(LocalDateTime lastRunTime) {
        this.lastRunTime = lastRunTime;
    }

    public String getLastRunStatus() {
        return lastRunStatus;
    }

    public void setLastRunStatus(String lastRunStatus) {
        this.lastRunStatus = lastRunStatus;
    }
}
