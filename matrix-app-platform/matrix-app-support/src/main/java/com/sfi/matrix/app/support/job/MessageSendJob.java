package com.sfi.matrix.app.support.job;

import com.sfi.matrix.app.support.service.MessageService;
import com.sfi.matrix.boot.starter.job.AbstractJob;
import com.sfi.matrix.boot.starter.job.Job;
import com.sfi.matrix.boot.starter.job.JobContext;
import org.springframework.stereotype.Component;

/**
 * 消息发送驱动任务：扫描待发消息并发送。
 *
 * <p>严格按 {@link AbstractJob} 规范实现——只写 {@link #doExecute} 业务逻辑，调度频率走
 * cron 配置占位符（改配置不发版），分布式锁/执行日志/失败告警由基类统一处理。
 * 将来切换 PowerJob：把 {@code matrix-boot.job.engine=none}，控制台用
 * {@code PowerJobJobAdapter} + 参数 {@code {"jobName":"消息发送"}} 触发，本类零改动。</p>
 *
 * @author lianghang
 */
@Component
// name 必须用 ASCII：框架 jobKey = name 的非字母数字替换为 '-'，中文名会变成 '----'
// 导致 Spring 配置属性名 matrix-boot.job.jobs.----.params 非法而注册失败。
@Job(name = "message-send", cron = "${matrix.message.send-cron:0/10 * * * * ?}",
        enabled = "${matrix.message.send-enabled:true}", lockLeaseSeconds = 300)
public class MessageSendJob extends AbstractJob {

    private final MessageService messageService;

    /** 单次扫描处理上限，防止一次任务跑太久 */
    private final int batchSize;

    public MessageSendJob(MessageService messageService,
                          @org.springframework.beans.factory.annotation.Value("${matrix.message.batch-size:100}") int batchSize) {
        this.messageService = messageService;
        this.batchSize = batchSize;
    }

    @Override
    protected void doExecute(JobContext context) {
        int processed = messageService.processPending(batchSize);
        log.debug("[message-job] 本轮处理消息 {} 条", processed);
    }
}
