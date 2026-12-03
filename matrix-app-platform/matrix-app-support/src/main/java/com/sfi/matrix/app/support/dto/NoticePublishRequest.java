package com.sfi.matrix.app.support.dto;

import javax.validation.constraints.NotBlank;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 公告发布请求。
 *
 * @author lianghang
 */
public class NoticePublishRequest {

    @NotBlank(message = "标题不能为空")
    private String title;

    @NotBlank(message = "正文不能为空")
    private String content;

    /** 范围：ALL / ROLE / DEPT / SPECIFIED */
    @NotBlank(message = "范围类型不能为空")
    private String scopeType;

    /** 范围值：ROLE=角色ID列表，DEPT=部门ID列表，SPECIFIED=accountId列表，ALL 可空 */
    private List<String> scopeValue;

    private Boolean topFlag = Boolean.FALSE;

    /** 定时发布：为空则立即发布 */
    private LocalDateTime publishTime;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getScopeType() {
        return scopeType;
    }

    public void setScopeType(String scopeType) {
        this.scopeType = scopeType;
    }

    public List<String> getScopeValue() {
        return scopeValue;
    }

    public void setScopeValue(List<String> scopeValue) {
        this.scopeValue = scopeValue;
    }

    public Boolean getTopFlag() {
        return topFlag;
    }

    public void setTopFlag(Boolean topFlag) {
        this.topFlag = topFlag;
    }

    public LocalDateTime getPublishTime() {
        return publishTime;
    }

    public void setPublishTime(LocalDateTime publishTime) {
        this.publishTime = publishTime;
    }
}
