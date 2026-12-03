package com.sfi.matrix.app.support.service;

import com.sfi.matrix.app.support.entity.SysUserMessage;
import com.sfi.matrix.app.support.repository.SysUserMessageRepository;
import com.sfi.matrix.boot.core.exception.BizException;
import com.sfi.matrix.boot.core.exception.GlobalErrorCode;
import com.sfi.matrix.boot.core.identity.LoginContext;
import com.sfi.matrix.boot.core.identity.LoginUser;
import com.sfi.matrix.boot.data.jpa.service.BaseService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 站内信服务：当前用户消息列表、未读数、标记已读。
 *
 * <p>接收人严格用 {@link LoginUser#accountId}，所有查询/更新都带 accountId 条件，
 * 用户只能看到和操作自己的消息，防越权。身份取自 core 的 LoginContext。</p>
 *
 * @author lianghang
 */
@Service
public class UserMessageService extends BaseService<SysUserMessage> {

    private final SysUserMessageRepository userMessageRepository;

    public UserMessageService(SysUserMessageRepository userMessageRepository) {
        super(userMessageRepository);
        this.userMessageRepository = userMessageRepository;
    }

    /** 当前账号站内信列表（未读优先按时间倒序，这里按 id 倒序即时间序）。 */
    public List<SysUserMessage> listMine() {
        return userMessageRepository.findByAccountIdAndDeletedFalseOrderByIdDesc(currentAccountId());
    }

    /** 未读条数（铃铛角标）。 */
    public long unreadCount() {
        return userMessageRepository.countByAccountIdAndReadFlagFalseAndDeletedFalse(currentAccountId());
    }

    /** 标记已读：仅本人消息。 */
    @Transactional(rollbackFor = Exception.class)
    public int markRead(Long id) {
        int n = userMessageRepository.markRead(id, currentAccountId(), LocalDateTime.now());
        if (n == 0) {
            throw BizException.of(GlobalErrorCode.NOT_FOUND, "消息不存在或不属于当前用户");
        }
        return n;
    }

    /** 全部标记已读。 */
    @Transactional(rollbackFor = Exception.class)
    public int markAllRead() {
        return userMessageRepository.markAllRead(currentAccountId(), LocalDateTime.now());
    }

    private String currentAccountId() {
        LoginUser user = LoginContext.current();
        if (user == null || user.getAccountId() == null) {
            throw BizException.of(GlobalErrorCode.UNAUTHORIZED, "未登录");
        }
        return String.valueOf(user.getAccountId());
    }
}
