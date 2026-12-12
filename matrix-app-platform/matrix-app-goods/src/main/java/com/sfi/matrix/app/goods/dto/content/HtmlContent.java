package com.sfi.matrix.app.goods.dto.content;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 富文本内容：{@code {"html":"..."}}。
 *
 * @author lianghang
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HtmlContent implements GoodsBlockContent {

    /** 富文本 HTML */
    private String html;

    public String getHtml() { return html; }
    public void setHtml(String html) { this.html = html; }
}
