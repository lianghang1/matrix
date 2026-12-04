package com.sfi.matrix.app.support.entity;

import com.sfi.matrix.boot.data.jpa.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Lob;
import javax.persistence.Table;
import java.time.LocalDateTime;

/**
 * 数据变更痕迹：标注 {@code @DataChange} 的实体在事务提交后异步落一条。
 *
 * <p>平台级审计表，不加租户 {@code @Filter}——与访问/操作日志同理：跨租户追溯
 * 与匿名链路排查都要能查；租户维度由业务记录本身（recordId 指向的实体）承载。</p>
 *
 * @author lianghang
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "sys_change_log")
public class SysChangeLog extends BaseEntity {

    /** 业务对象名（@DataChange value） */
    @Column(name = "business_name")
    private String businessName;

    /** 数据库表名 */
    @Column(name = "table_name")
    private String tableName;

    /** 记录主键（字符串化，兼容雪花 Long） */
    @Column(name = "record_id")
    private String recordId;

    /** INSERT / UPDATE / DELETE */
    @Column(name = "operate_type")
    private String operateType;

    /** 字段级变更明细 JSON（field/oldValue/newValue） */
    @Lob
    @Column(name = "changes")
    private String changes;

    /** 操作人 accountId */
    @Column(name = "operator")
    private String operator;

    /** 链路追踪ID */
    @Column(name = "trace_id")
    private String traceId;

    /** 变更发生时间 */
    @Column(name = "occurred_at")
    private LocalDateTime occurredAt;
}
