package com.sfi.matrix.app.support.service;

import com.sfi.conflux.notify.api.NotificationMessage;
import com.sfi.conflux.notify.api.NotificationSendRequest;
import com.sfi.conflux.notify.channels.message.feishu.FeishuTextMsg;
import com.sfi.conflux.notify.channels.message.wecom.robot.WeComRobotMarkdownMsg;
import com.sfi.conflux.notify.channels.support.NotifyChannels;
import com.sfi.matrix.boot.core.exception.BizException;
import com.sfi.matrix.boot.core.exception.GlobalErrorCode;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 第三方渠道消息构造器：把消息中心的通用内容（title/content/recipient/params）转成
 * conflux-notify 各渠道要求的消息对象。
 *
 * <p>渠道编码即一份凭证/应用形态，消息类型由 bean 决定：飞书文本、企微机器人、
 * 短信走通用请求。新增渠道/消息类型在此补一个分支即可，消息中心主链路不改。</p>
 *
 * <p>站内信（inbox）不走本工厂——它是本系统自己的消息，直接落 sys_user_message。</p>
 *
 * @author lianghang
 */
@Component
public class ThirdPartyMessageFactory {

    /** 站内信渠道编码（本系统自有，不经 conflux-notify） */
    public static final String CHANNEL_INBOX = "inbox";

    public NotificationMessage build(String channelCode, String bizId, String recipient,
                                     String title, String content, Map<String, String> params) {
        if (channelCode == null || channelCode.isEmpty()) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "渠道编码不能为空");
        }
        // 飞书文本：recipient 为 receiveId，content 为文本
        if (NotifyChannels.FEISHU.equals(channelCode)) {
            FeishuTextMsg msg = new FeishuTextMsg();
            msg.setReceiveIdType("open_id");
            msg.setReceiveId(recipient);
            msg.setText(title + "\n" + content);
            return msg;
        }
        // 企业微信机器人：recipient 为 webhookKey，content 用 markdown
        if (NotifyChannels.WECHAT_WECOM.equals(channelCode)) {
            return new WeComRobotMarkdownMsg()
                    .setWebhookKey(recipient)
                    .setContent("**" + title + "**\n" + content);
        }
        // 短信及未特殊适配的渠道：统一用通用请求（content 为模板变量载体，phone 为接收人）
        NotificationSendRequest req = new NotificationSendRequest()
                .setChannelCode(channelCode)
                .setBizId(bizId)
                .setPhone(recipient)
                .setContent(content);
        if (params != null) {
            req.setParams(params);
        }
        return req;
    }
}
