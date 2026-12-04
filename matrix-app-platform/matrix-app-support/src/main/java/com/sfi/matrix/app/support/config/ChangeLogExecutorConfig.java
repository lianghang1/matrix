package com.sfi.matrix.app.support.config;

import com.sfi.matrix.boot.web.trace.TraceTaskDecorator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * 数据变更痕迹专用线程池：与业务 {@code matrixAsyncExecutor} 隔离。
 *
 * <p>痕迹是"尽力而为"的副动作，队列打满时丢弃而非 {@code CallerRunsPolicy} 回落业务线程——
 * 宁可丢一条痕迹，也不能因痕迹堆积拖慢业务请求。线程数按旁路审计的轻量写入定，不抢占业务资源。</p>
 *
 * @author lianghang
 */
@Configuration
public class ChangeLogExecutorConfig {

    private static final Logger log = LoggerFactory.getLogger(ChangeLogExecutorConfig.class);

    /** 痕迹落库专用池 Bean 名，消费者 @Async 按此名指定。 */
    public static final String EXECUTOR_NAME = "changeLogExecutor";

    @Bean(EXECUTOR_NAME)
    public ThreadPoolTaskExecutor changeLogExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(500);
        executor.setThreadNamePrefix("change-log-");
        // 透传 MDC/TTL 上下文（obtained 事件对象已带齐数据，此处仅为链路日志连贯）
        executor.setTaskDecorator(new TraceTaskDecorator());
        // 队列满 → 丢弃 + 告警，绝不回落业务线程
        executor.setRejectedExecutionHandler((Runnable r, ThreadPoolExecutor e) ->
                log.warn("[change-log] 痕迹队列已满，丢弃一条痕迹（不影响业务）"));
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(10);
        return executor;
    }
}
