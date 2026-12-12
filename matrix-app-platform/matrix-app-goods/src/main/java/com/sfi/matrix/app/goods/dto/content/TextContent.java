package com.sfi.matrix.app.goods.dto.content;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 纯文字内容：{@code {"text":"..."}}。
 *
 * @author lianghang
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TextContent implements GoodsBlockContent {

    /** 文字内容 */
    private String text;

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
}
