package com.sfi.matrix.app.support.controller;

import com.sfi.matrix.app.support.constant.SupportConstants;
import com.sfi.matrix.app.support.entity.SysUserMessage;
import com.sfi.matrix.app.support.service.UserMessageService;
import com.sfi.matrix.boot.core.result.R;
import com.sfi.matrix.boot.web.security.permission.RequirePerm;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 站内信接口（当前用户视角）：列表、未读数、标记已读。
 *
 * <p>数据严格限定当前登录账号（accountId），与消息中心管理接口（平台视角）分离。
 * 任何登录用户都可访问自己的站内信，不要求平台管理权限。</p>
 *
 * @author lianghang
 */
@RestController
@RequestMapping("/api/user-message")
public class UserMessageController {

    private final UserMessageService userMessageService;

    public UserMessageController(UserMessageService userMessageService) {
        this.userMessageService = userMessageService;
    }

    /** 我的站内信列表 */
    @GetMapping("/list")
    public R<List<SysUserMessage>> list() {
        return R.ok(userMessageService.listMine());
    }

    /** 未读条数（铃铛角标） */
    @GetMapping("/unread-count")
    public R<Long> unreadCount() {
        return R.ok(userMessageService.unreadCount());
    }

    @PostMapping("/read")
    public R<Integer> markRead(@RequestParam Long id) {
        return R.ok(userMessageService.markRead(id));
    }

    @PostMapping("/read-all")
    public R<Integer> markAllRead() {
        return R.ok(userMessageService.markAllRead());
    }
}
