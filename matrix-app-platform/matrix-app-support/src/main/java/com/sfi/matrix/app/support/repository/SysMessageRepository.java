package com.sfi.matrix.app.support.repository;

import com.sfi.matrix.app.support.entity.SysMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 消息记录 Repository。
 *
 * @author lianghang
 */
@Repository
public interface SysMessageRepository extends JpaRepository<SysMessage, Long>, JpaSpecificationExecutor<SysMessage> {

    Optional<SysMessage> findByBizIdAndChannelCodeAndRecipientAndDeletedFalse(
            String bizId, String channelCode, String recipient);

    /**
     * 单条 CAS 领取：PENDING → SENDING，仅当仍为 PENDING 且退避时间已到。
     *
     * <p>返回更新条数（1=领取成功，0=已被其他实例领取/状态已变）。发送任务先查候选列表，
     * 再逐条 CAS，保证多实例并发下同一条只被一个节点发送；配合任务分布式锁双重保险。</p>
     */
    @Modifying
    @Query("update SysMessage m set m.status = 'SENDING' " +
            "where m.id = :id and m.status = 'PENDING' and m.deleted = false " +
            "and (m.nextSendTime is null or m.nextSendTime <= :now)")
    int claim(@Param("id") Long id, @Param("now") LocalDateTime now);

    /** 查询待发候选（退避过滤在 CAS 阶段再校验一次） */
    List<SysMessage> findByStatusAndDeletedFalseOrderByIdAsc(String status);

    List<SysMessage> findByStatusInAndDeletedFalseOrderByIdAsc(List<String> statuses);

    /** 公告按 bizId 查全部接收人记录（发布/撤回/置顶用） */
    List<SysMessage> findByBizIdAndBizTypeAndDeletedFalse(String bizId, String bizType);

    /** 公告列表：查全部公告记录（按 bizId 聚合由 Service 完成，公告量小） */
    List<SysMessage> findByBizTypeAndDeletedFalseOrderByIdDesc(String bizType);

    /** 撤回公告：批量改发布状态 */
    @Modifying
    @Query("update SysMessage m set m.publishStatus = :status " +
            "where m.bizId = :bizId and m.bizType = 'NOTICE' and m.deleted = false")
    int updatePublishStatus(@Param("bizId") String bizId, @Param("status") String status);

    /** 置顶公告：批量改置顶标记 */
    @Modifying
    @Query("update SysMessage m set m.topFlag = :top " +
            "where m.bizId = :bizId and m.bizType = 'NOTICE' and m.deleted = false")
    int updateTopFlag(@Param("bizId") String bizId, @Param("top") boolean top);

}
