package com.sfi.matrix.app.iam.log;

import com.sfi.matrix.app.iam.entity.SysAccessLog;
import com.sfi.matrix.app.iam.repository.SysAccessLogRepository;
import com.sfi.matrix.boot.common.accesslog.AccessLogRecord;
import com.sfi.matrix.boot.common.accesslog.AccessLogRecorder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import java.util.concurrent.Executor;

/**
 * 访问日志落库实现：框架采集的 {@link AccessLogRecord} → 业务实体 {@link SysAccessLog} → 异步落库。
 *
 * <p>这是框架与业务在访问日志上的唯一接缝：starter-web 只认 {@link AccessLogRecorder} 接口，
 * 本实现负责映射到本项目的表结构。全程吞异常——访问日志是旁路审计，绝不能影响业务主流程。</p>
 *
 * <p>在请求线程同步完成字段映射（此时可安全读取记录快照），异步仅执行 save；拿不到专用
 * 线程池时退化为同步 save（测试/精简环境）。</p>
 *
 * @author lianghang
 */
@Component
public class AccessLogRecorderImpl implements AccessLogRecorder {

    private static final Logger log = LoggerFactory.getLogger(AccessLogRecorderImpl.class);

    private final SysAccessLogRepository repository;
    private final ObjectProvider<ThreadPoolTaskExecutor> asyncExecutorProvider;

    public AccessLogRecorderImpl(SysAccessLogRepository repository,
                                 @Qualifier("matrixAsyncExecutor") ObjectProvider<ThreadPoolTaskExecutor> asyncExecutorProvider) {
        this.repository = repository;
        this.asyncExecutorProvider = asyncExecutorProvider;
    }

    @Override
    public void record(AccessLogRecord source) {
        if (source == null) {
            return;
        }
        try {
            SysAccessLog entity = toEntity(source);
            Executor executor = resolveExecutor();
            if (executor != null) {
                executor.execute(() -> saveQuietly(entity));
            } else {
                saveQuietly(entity);
            }
        } catch (Exception e) {
            log.debug("[access] 访问日志落库预处理失败，忽略: {}", e.getMessage());
        }
    }

    private void saveQuietly(SysAccessLog entity) {
        try {
            repository.save(entity);
        } catch (Exception e) {
            log.warn("[access] 访问日志写入失败，忽略: {}", e.getMessage());
        }
    }

    private Executor resolveExecutor() {
        try {
            return asyncExecutorProvider.getIfAvailable();
        } catch (Exception e) {
            return null;
        }
    }

    private SysAccessLog toEntity(AccessLogRecord r) {
        SysAccessLog e = new SysAccessLog();
        e.setTraceId(r.getTraceId());
        e.setUserId(r.getUserId());
        e.setUsername(r.getUsername());
        e.setUserType(r.getUserType());
        e.setTenantId(r.getTenantId());
        e.setRequestMethod(r.getRequestMethod());
        e.setRequestUri(r.getRequestUri());
        e.setQueryString(r.getQueryString());
        e.setRequestBody(r.getRequestBody());
        e.setRequestBodyTruncated(r.getRequestBodyTruncated());
        e.setClientIp(r.getClientIp());
        e.setIpRegion(r.getIpRegion());
        e.setUserAgent(r.getUserAgent());
        e.setBrowser(r.getBrowser());
        e.setOs(r.getOs());
        e.setDeviceId(r.getDeviceId());
        e.setHttpStatus(r.getHttpStatus());
        e.setResultCode(r.getResultCode());
        e.setResultMsg(r.getResultMsg());
        e.setSuccess(r.getSuccess());
        e.setErrorMsg(r.getErrorMsg());
        e.setErrorStack(r.getErrorStack());
        e.setResponseBody(r.getResponseBody());
        e.setResponseBodyTruncated(r.getResponseBodyTruncated());
        e.setModule(r.getModule());
        e.setOperation(r.getOperation());
        e.setBeginTime(r.getBeginTime());
        e.setEndTime(r.getEndTime());
        e.setDurationMs(r.getDurationMs());
        // 快照在请求线程已取齐，审计字段手动补齐，避免异步线程无登录上下文时取不到
        e.setCreateTime(r.getBeginTime());
        e.setCreateBy(r.getUsername());
        return e;
    }
}
