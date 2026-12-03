package com.sfi.matrix.app.support.config;

import com.sfi.conflux.common.util.JsonUtils;
import com.sfi.matrix.app.support.entity.SysJob;
import com.sfi.matrix.app.support.repository.SysJobRepository;
import com.sfi.matrix.boot.starter.job.JobConfigProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;

/**
 * 任务配置的数据库提供方：读 sys_job 覆盖代码 {@code @Job} 注解默认。
 *
 * <p>启动期（{@code JobRegistrar.afterSingletonsInstantiated}）被调用，此时若表不存在/查询失败
 * 必须回退代码默认、绝不让启动失败——因此所有查询都 try/catch 吞异常。表无记录时返回 empty
 * 自动回退；cron/enabled/params 各自独立回退，互不影响。</p>
 *
 * @author lianghang
 */
@Component
public class DbJobConfigProvider implements JobConfigProvider {

    private static final Logger log = LoggerFactory.getLogger(DbJobConfigProvider.class);

    private final SysJobRepository jobRepository;

    public DbJobConfigProvider(SysJobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    @Override
    public Optional<JobOverride> find(String jobKey) {
        SysJob job = findSafe(jobKey);
        if (job == null || job.getCron() == null || job.getCron().isEmpty()) {
            return Optional.empty();
        }
        boolean enabled = job.getEnabled() == null || job.getEnabled();
        return Optional.of(new JobOverride(job.getCron(), enabled));
    }

    @Override
    public Optional<Map<String, String>> findParams(String jobKey) {
        SysJob job = findSafe(jobKey);
        if (job == null || job.getParams() == null || job.getParams().isEmpty()) {
            return Optional.empty();
        }
        try {
            Map<String, Object> raw = JsonUtils.toMap(job.getParams());
            Map<String, String> params = new java.util.LinkedHashMap<>();
            raw.forEach((k, v) -> params.put(k, v == null ? "" : String.valueOf(v)));
            return Optional.of(params);
        } catch (Exception e) {
            log.warn("[job] 解析任务参数失败，回退环境配置: {} reason={}", jobKey, e.getMessage());
            return Optional.empty();
        }
    }

    private SysJob findSafe(String jobKey) {
        try {
            return jobRepository.findByJobKeyAndDeletedFalse(jobKey).orElse(null);
        } catch (Exception e) {
            // 启动期表可能尚未建好，静默回退代码默认
            log.debug("[job] 读取任务配置失败，回退代码默认: {} reason={}", jobKey, e.getMessage());
            return null;
        }
    }
}
