package com.sfi.matrix.app.support.job;

import com.sfi.matrix.app.support.entity.SysJobRunLog;
import com.sfi.matrix.app.support.repository.SysJobRunLogRepository;
import com.sfi.matrix.boot.core.constant.TraceConstants;
import com.sfi.matrix.boot.starter.job.JobRunLogSink;
import com.sfi.matrix.boot.starter.job.config.JobRegistrar;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 任务执行日志落库实现：框架 {@link JobRunLogSink} → 业务表 sys_job_run_log。
 *
 * <p>补齐框架注释里提到但一直未实现的 {@code JpaJobRunLogSink}。begin 在任务调度线程同步写
 * 一行 RUNNING 拿到 id，finish 按 id 回写终态/耗时/错误——任务本就在独立调度线程执行，不阻塞
 * 请求链路，同步写更可靠（无异步竞态、begin 的 id 立即可用）。全程吞异常：执行日志是旁路，
 * 绝不能影响任务本身。</p>
 *
 * <p>接口只传 jobName（展示名），jobKey 通过注册表 {@link JobRegistrar#views()} 反查；
 * 反查失败时 jobKey 留空，不影响日志落库。</p>
 *
 * @author lianghang
 */
@Component
public class JpaJobRunLogSink implements JobRunLogSink {

    private static final Logger log = LoggerFactory.getLogger(JpaJobRunLogSink.class);

    private final SysJobRunLogRepository repository;
    private final ObjectProvider<JobRegistrar> registrarProvider;

    public JpaJobRunLogSink(SysJobRunLogRepository repository,
                            ObjectProvider<JobRegistrar> registrarProvider) {
        this.repository = repository;
        this.registrarProvider = registrarProvider;
    }

    @Override
    public Long begin(String jobName) {
        try {
            SysJobRunLog entity = new SysJobRunLog();
            entity.setJobKey(resolveJobKey(jobName));
            entity.setJobName(jobName);
            entity.setStartTime(LocalDateTime.now());
            entity.setStatus("RUNNING");
            entity.setTraceId(MDC.get(TraceConstants.TRACE_ID_KEY));
            return repository.save(entity).getId();
        } catch (Exception e) {
            log.warn("[job-log] 执行日志 begin 写入失败，忽略: {}", e.getMessage());
            return null;
        }
    }

    @Override
    public void finish(Long runLogId, String status, long costMillis, Exception error) {
        if (runLogId == null) {
            return;
        }
        try {
            SysJobRunLog entity = repository.findById(runLogId).orElse(null);
            if (entity == null) {
                return;
            }
            entity.setEndTime(LocalDateTime.now());
            entity.setStatus(status);
            entity.setCostMillis(costMillis);
            if (error != null) {
                entity.setErrorMsg(truncate(stackTrace(error), 4000));
            }
            repository.save(entity);
        } catch (Exception e) {
            log.warn("[job-log] 执行日志 finish 回写失败，忽略: {}", e.getMessage());
        }
    }

    /** 按展示名反查 jobKey；engine=none 或反查失败时返回 null（不影响落库） */
    private String resolveJobKey(String jobName) {
        try {
            JobRegistrar registrar = registrarProvider.getIfAvailable();
            if (registrar == null || jobName == null) {
                return null;
            }
            for (JobRegistrar.JobInfo info : registrar.views()) {
                if (jobName.equals(info.getJobName())) {
                    return info.getJobKey();
                }
            }
        } catch (Exception e) {
            log.debug("[job-log] jobKey 反查失败: {}", e.getMessage());
        }
        return null;
    }

    private static String stackTrace(Exception e) {
        java.io.StringWriter sw = new java.io.StringWriter();
        e.printStackTrace(new java.io.PrintWriter(sw));
        return sw.toString();
    }

    private static String truncate(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
