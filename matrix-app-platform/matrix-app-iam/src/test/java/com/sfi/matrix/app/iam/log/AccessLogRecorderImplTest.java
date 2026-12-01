package com.sfi.matrix.app.iam.log;

import com.sfi.matrix.app.iam.entity.SysAccessLog;
import com.sfi.matrix.app.iam.repository.SysAccessLogRepository;
import com.sfi.matrix.boot.common.accesslog.AccessLogRecord;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AccessLogRecorderImpl 单测：验证框架采集快照到业务实体的完整字段映射，
 * 无线程池时同步落库、有线程池时提交异步。
 *
 * @author lianghang
 */
class AccessLogRecorderImplTest {

    @Test
    void mapsAllFieldsAndSavesSyncWhenNoExecutor() {
        SysAccessLogRepository repository = mock(SysAccessLogRepository.class);
        ObjectProvider<ThreadPoolTaskExecutor> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(null);

        AccessLogRecorderImpl recorder = new AccessLogRecorderImpl(repository, provider);
        LocalDateTime now = LocalDateTime.now();

        AccessLogRecord r = new AccessLogRecord();
        r.setTraceId("trace-1");
        r.setUserId(1001L);
        r.setUsername("zhangsan");
        r.setUserType("OPERATOR");
        r.setTenantId("T001");
        r.setRequestMethod("POST");
        r.setRequestUri("/api/user/save");
        r.setQueryString("a=1");
        r.setRequestBody("{\"name\":\"张三\"}");
        r.setRequestBodyTruncated(Boolean.TRUE);
        r.setClientIp("10.0.0.1");
        r.setIpRegion("中国|广东|深圳");
        r.setUserAgent("Chrome/120");
        r.setBrowser("Chrome 120");
        r.setOs("Windows 10/11");
        r.setDeviceId("dev-001");
        r.setHttpStatus(200);
        r.setResultCode(0);
        r.setResultMsg("成功");
        r.setSuccess(Boolean.TRUE);
        r.setResponseBody("{\"code\":0}");
        r.setModule("iam");
        r.setOperation("saveUser");
        r.setBeginTime(now);
        r.setEndTime(now.plusSeconds(1));
        r.setDurationMs(1000L);

        recorder.record(r);

        ArgumentCaptor<SysAccessLog> captor = ArgumentCaptor.forClass(SysAccessLog.class);
        verify(repository).save(captor.capture());
        SysAccessLog e = captor.getValue();
        assertEquals("trace-1", e.getTraceId());
        assertEquals(1001L, e.getUserId());
        assertEquals("zhangsan", e.getUsername());
        assertEquals("OPERATOR", e.getUserType());
        assertEquals("T001", e.getTenantId());
        assertEquals("POST", e.getRequestMethod());
        assertEquals("/api/user/save", e.getRequestUri());
        assertEquals("{\"name\":\"张三\"}", e.getRequestBody());
        assertEquals(Boolean.TRUE, e.getRequestBodyTruncated());
        assertEquals("10.0.0.1", e.getClientIp());
        assertEquals("中国|广东|深圳", e.getIpRegion());
        assertEquals("Chrome 120", e.getBrowser());
        assertEquals("Windows 10/11", e.getOs());
        assertEquals("dev-001", e.getDeviceId());
        assertEquals(200, e.getHttpStatus());
        assertEquals(0, e.getResultCode());
        assertEquals(Boolean.TRUE, e.getSuccess());
        assertEquals("iam", e.getModule());
        assertEquals("saveUser", e.getOperation());
        assertEquals(now, e.getBeginTime());
        assertEquals(1000L, e.getDurationMs());
        assertEquals("zhangsan", e.getCreateBy());
    }

    @Test
    void submitsToExecutorWhenAvailable() {
        SysAccessLogRepository repository = mock(SysAccessLogRepository.class);
        ObjectProvider<ThreadPoolTaskExecutor> provider = mock(ObjectProvider.class);
        ThreadPoolTaskExecutor executor = mock(ThreadPoolTaskExecutor.class);
        when(provider.getIfAvailable()).thenReturn(executor);

        AccessLogRecorderImpl recorder = new AccessLogRecorderImpl(repository, provider);
        AccessLogRecord r = new AccessLogRecord();
        r.setRequestUri("/api/x");
        r.setSuccess(Boolean.TRUE);
        r.setBeginTime(LocalDateTime.now());

        recorder.record(r);

        verify(executor).execute(any(Runnable.class));
        // 异步提交，同步阶段不应直接 save
        verify(repository, never()).save(any(SysAccessLog.class));
    }
}
