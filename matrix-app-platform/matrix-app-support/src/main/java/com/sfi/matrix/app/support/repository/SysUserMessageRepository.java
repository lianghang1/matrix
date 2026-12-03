package com.sfi.matrix.app.support.repository;

import com.sfi.matrix.app.support.entity.SysUserMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 站内信 Repository。
 *
 * @author lianghang
 */
@Repository
public interface SysUserMessageRepository extends JpaRepository<SysUserMessage, Long> {

    List<SysUserMessage> findByAccountIdAndDeletedFalseOrderByIdDesc(String accountId);

    long countByAccountIdAndReadFlagFalseAndDeletedFalse(String accountId);

    /** 标记已读（按消息ID + 接收人，防越权改他人消息） */
    @Modifying
    @Query("update SysUserMessage m set m.readFlag = true, m.readTime = :now " +
            "where m.id = :id and m.accountId = :accountId and m.deleted = false")
    int markRead(@Param("id") Long id, @Param("accountId") String accountId, @Param("now") LocalDateTime now);

    /** 全部标记已读 */
    @Modifying
    @Query("update SysUserMessage m set m.readFlag = true, m.readTime = :now " +
            "where m.accountId = :accountId and m.readFlag = false and m.deleted = false")
    int markAllRead(@Param("accountId") String accountId, @Param("now") LocalDateTime now);
}
