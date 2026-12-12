package com.sfi.matrix.app.goods.dto.content;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 图片内容：入库只存文件服务 id 与展示文案，可访问地址在读取时按 fileId 解析注入。
 * 入库 JSON：{@code {"fileId":...,"title":"...","alt":"..."}}
 *
 * @author lianghang
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ImageContent implements GoodsBlockContent {

    /** 文件服务 id（入库稳定字段） */
    private Long fileId;
    /** 标题 */
    private String title;
    /** 替代文本 */
    private String alt;

    /** 可访问地址（读取时解析，不入库） */
    private String url;
    /** 缩略图可访问地址（读取时解析，不入库） */
    private String thumbUrl;

    public Long getFileId() { return fileId; }
    public void setFileId(Long fileId) { this.fileId = fileId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getAlt() { return alt; }
    public void setAlt(String alt) { this.alt = alt; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public String getThumbUrl() { return thumbUrl; }
    public void setThumbUrl(String thumbUrl) { this.thumbUrl = thumbUrl; }
}
