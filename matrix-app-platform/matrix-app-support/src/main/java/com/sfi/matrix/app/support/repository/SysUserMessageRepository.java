package com.sfi.matrix.app.support.repository;

import com.sfi.matrix.app.support.entity.SysUserMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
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
public interface SysUserMessageRepository extends JpaRepository<SysUserMessage, Long>, JpaSpecificationExecutor<SysUserMessage> {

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

    /** 公告已读人数（按 bizId 统计） */
    @Query("select count(u) from SysUserMessage u where u.bizId = :bizId and u.readFlag = true and u.deleted = false")
    long countReadByBizId(@Param("bizId") String bizId);

    /** 公告接收人数（按 bizId 统计，不含已逻辑删除的撤回记录） */
    @Query("select count(u) from SysUserMessage u where u.bizId = :bizId and u.deleted = false")
    long countReceiverByBizId(@Param("bizId") String bizId);

    /** 当前账号的公告列表（category=NOTICE，置顶优先+时间倒序） */
    List<SysUserMessage> findByAccountIdAndCategoryAndDeletedFalseOrderByTopFlagDescIdDesc(
            String accountId, String category);

    /** 公告置顶同步到用户站内信（按 bizId） */
    @Modifying
    @Query("update SysUserMessage u set u.topFlag = :top where u.bizId = :bizId and u.deleted = false")
    int updateUserMessageTopFlag(@Param("bizId") String bizId, @Param("top") boolean top);

    /** 撤回公告：逻辑删除用户端站内信 */
    @Modifying
    @Query("update SysUserMessage u set u.deleted = true where u.bizId = :bizId and u.deleted = false")
    int withdrawUserMessages(@Param("bizId") String bizId);
}
