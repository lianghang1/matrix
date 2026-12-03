package com.sfi.matrix.app.support.dto;

import java.time.LocalDateTime;

/**
 * 公告列表视图：一条公告（bizId）聚合一条，含已读统计。
 *
 * @author lianghang
 */
public class NoticeVO {

    private String bizId;
    private String title;
    private String content;
    private String scopeType;
    private String scopeValue;
    private Boolean topFlag;
    private String publishStatus;
    private LocalDateTime publishTime;
    private String publisher;
    private LocalDateTime createTime;
    /** 接收人数 */
    private long receiverCount;
    /** 已读人数 */
    private long readCount;

    public String getBizId() {
        return bizId;
    }

    public void setBizId(String bizId) {
        this.bizId = bizId;
    }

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

    public String getScopeValue() {
        return scopeValue;
    }

    public void setScopeValue(String scopeValue) {
        this.scopeValue = scopeValue;
    }

    public Boolean getTopFlag() {
        return topFlag;
    }

    public void setTopFlag(Boolean topFlag) {
        this.topFlag = topFlag;
    }

    public String getPublishStatus() {
        return publishStatus;
    }

    public void setPublishStatus(String publishStatus) {
        this.publishStatus = publishStatus;
    }

    public LocalDateTime getPublishTime() {
        return publishTime;
    }

    public void setPublishTime(LocalDateTime publishTime) {
        this.publishTime = publishTime;
    }

    public String getPublisher() {
        return publisher;
    }

    public void setPublisher(String publisher) {
        this.publisher = publisher;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public long getReceiverCount() {
        return receiverCount;
    }

    public void setReceiverCount(long receiverCount) {
        this.receiverCount = receiverCount;
    }

    public long getReadCount() {
        return readCount;
    }

    public void setReadCount(long readCount) {
        this.readCount = readCount;
    }
}
