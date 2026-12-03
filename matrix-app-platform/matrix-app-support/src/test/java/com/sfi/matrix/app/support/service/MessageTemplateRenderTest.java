package com.sfi.matrix.app.support.service;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 消息模板渲染单测：变量替换、缺失变量保留、空参数。
 *
 * @author lianghang
 */
class MessageTemplateRenderTest {

    @Test
    void 替换已提供变量() {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("name", "张三");
        params.put("amount", 100);
        String text = "您好 ${name}，您的账单金额为 ${amount} 元";
        assertEquals("您好 张三，您的账单金额为 100 元",
                MessageTemplateService.renderVars(text, params));
    }

    @Test
    void 缺失变量保留原样不报错() {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("name", "李四");
        String text = "您好 ${name}，工单 ${orderNo} 待处理";
        assertEquals("您好 李四，工单 ${orderNo} 待处理",
                MessageTemplateService.renderVars(text, params));
    }

    @Test
    void 空参数与空文本() {
        assertEquals("原文", MessageTemplateService.renderVars("原文", null));
        assertEquals("", MessageTemplateService.renderVars("", null));
        assertEquals(null, MessageTemplateService.renderVars(null, null));
    }
}
