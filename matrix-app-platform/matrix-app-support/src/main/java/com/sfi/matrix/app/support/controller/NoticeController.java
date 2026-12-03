package com.sfi.matrix.app.support.controller;

import com.sfi.matrix.app.support.constant.SupportConstants;
import com.sfi.matrix.app.support.dto.NoticePublishRequest;
import com.sfi.matrix.app.support.dto.NoticeVO;
import com.sfi.matrix.app.support.entity.SysUserMessage;
import com.sfi.matrix.app.support.service.NoticeService;
import com.sfi.matrix.boot.core.result.R;
import com.sfi.matrix.boot.web.security.permission.RequirePerm;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/**
 * 通知公告管理接口：发布、撤回、置顶、删除、列表与已读统计。
 *
 * <p>复用消息中心两张表（sys_message / sys_user_message），公告范围 ALL/ROLE/DEPT/SPECIFIED。
 * 当前账号的公告查看走 {@code /api/notice/my-list}，无需平台管理权限（与站内信一致）。</p>
 *
 * @author lianghang
 */
@RequirePerm(SupportConstants.PERM_NOTICE)
@RestController
@RequestMapping("/api/notice")
public class NoticeController {

    private final NoticeService noticeService;

    public NoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    /** 公告列表（含已读统计，置顶优先） */
    @GetMapping("/list")
    public R<List<NoticeVO>> list() {
        return R.ok(noticeService.list());
    }

    /** 当前账号收到的公告（供消息中心"公告"Tab） */
    @GetMapping("/my-list")
    public R<List<SysUserMessage>> myList() {
        return R.ok(noticeService.listMineNotices());
    }

    /** 发布公告 */
    @RequirePerm(SupportConstants.PERM_NOTICE_SAVE)
    @PostMapping("/publish")
    public R<Integer> publish(@Valid @RequestBody NoticePublishRequest req) {
        return R.ok(noticeService.publish(req));
    }

    /** 撤回公告 */
    @RequirePerm(SupportConstants.PERM_NOTICE_SAVE)
    @PostMapping("/withdraw")
    public R<Integer> withdraw(@RequestBody NoticeKeyRequest req) {
        return R.ok(noticeService.withdraw(req.getBizId()));
    }

    /** 置顶/取消置顶 */
    @RequirePerm(SupportConstants.PERM_NOTICE_SAVE)
    @PostMapping("/top")
    public R<Integer> top(@RequestBody NoticeTopRequest req) {
        return R.ok(noticeService.top(req.getBizId(), req.getTop() != null && req.getTop()));
    }

    /** 删除公告 */
    @RequirePerm(SupportConstants.PERM_NOTICE_SAVE)
    @PostMapping("/delete")
    public R<Integer> delete(@RequestBody NoticeKeyRequest req) {
        return R.ok(noticeService.delete(req.getBizId()));
    }

    // ---------- 请求 DTO ----------

    public static class NoticeKeyRequest {
        private String bizId;

        public String getBizId() {
            return bizId;
        }

        public void setBizId(String bizId) {
            this.bizId = bizId;
        }
    }

    public static class NoticeTopRequest extends NoticeKeyRequest {
        private Boolean top;

        public Boolean getTop() {
            return top;
        }

        public void setTop(Boolean top) {
            this.top = top;
        }
    }
}
