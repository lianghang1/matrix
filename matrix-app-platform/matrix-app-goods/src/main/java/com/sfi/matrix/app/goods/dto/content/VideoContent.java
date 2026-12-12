package com.sfi.matrix.app.goods.dto.content;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 视频内容：入库只存视频与封面的文件服务 id 及标题，可访问地址在读取时解析注入。
 * 入库 JSON：{@code {"fileId":...,"coverFileId":...,"title":"..."}}
 *
 * @author lianghang
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class VideoContent implements GoodsBlockContent {

    /** 视频文件服务 id（入库稳定字段） */
    private Long fileId;
    /** 封面图片文件服务 id（入库稳定字段） */
    private Long coverFileId;
    /** 标题 */
    private String title;

    /** 视频可访问地址（读取时解析，不入库） */
    private String url;
    /** 封面可访问地址（读取时解析，不入库） */
    private String coverUrl;

    public Long getFileId() { return fileId; }
    public void setFileId(Long fileId) { this.fileId = fileId; }

    public Long getCoverFileId() { return coverFileId; }
    public void setCoverFileId(Long coverFileId) { this.coverFileId = coverFileId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public String getCoverUrl() { return coverUrl; }
    public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }
}
