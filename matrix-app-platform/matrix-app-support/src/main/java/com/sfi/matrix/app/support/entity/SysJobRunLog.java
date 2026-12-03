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
 * 定时任务执行日志：每次触发一行，记录起止时间、状态、耗时与失败原因。
 *
 * <p>由 {@code JpaJobRunLogSink} 经框架 {@code JobRunRecorder} 回调写入，与调度引擎无关
 * （simple 引擎与 PowerJob 适配都走同一执行包装）。平台级日志不加租户过滤。</p>
 *
 * @author lianghang
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "sys_job_run_log")
public class SysJobRunLog extends BaseEntity {

    @Column(name = "job_key")
    private String jobKey;

    @Column(name = "job_name")
    private String jobName;

    @Column(name = "start_time")
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    /** RUNNING / SUCCESS / FAIL */
    @Column(name = "status")
    private String status;

    @Column(name = "cost_millis")
    private Long costMillis;

    @Lob
    @Column(name = "error_msg")
    private String errorMsg;

    /** 任务执行期 traceId（与访问/操作日志互查） */
    @Column(name = "trace_id")
    private String traceId;
}
