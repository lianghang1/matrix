package com.sfi.matrix.app.support.service;

import com.sfi.conflux.common.util.JsonUtils;
import com.sfi.matrix.app.support.dto.JobSaveRequest;
import com.sfi.matrix.app.support.dto.JobVO;
import com.sfi.matrix.app.support.entity.SysJob;
import com.sfi.matrix.app.support.entity.SysJobRunLog;
import com.sfi.matrix.app.support.repository.SysJobRepository;
import com.sfi.matrix.app.support.repository.SysJobRunLogRepository;
import com.sfi.matrix.boot.core.exception.BizException;
import com.sfi.matrix.boot.core.exception.GlobalErrorCode;
import com.sfi.matrix.boot.core.request.PageParam;
import com.sfi.matrix.boot.core.result.PageResult;
import com.sfi.matrix.boot.starter.job.config.JobRegistrar;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 任务管理服务：把框架的注册表视图与 sys_job 覆盖配置合并给管理端，
 * 保存/启停后经 {@link JobRegistrar#apply} 即时生效，触发走 {@link JobRegistrar#triggerNow}。
 *
 * <p>任务清单以代码注册表为准——代码注册的任务自动出现，无需播种 sys_job；
 * sys_job 只是覆盖层。engine=none（外部引擎接管）时 registrar 不可用，相关动作报错提示。</p>
 *
 * @author lianghang
 */
@Service
public class JobManageService {

    private static final Logger log = LoggerFactory.getLogger(JobManageService.class);

    private final ObjectProvider<JobRegistrar> registrarProvider;
    private final SysJobRepository jobRepository;
    private final SysJobRunLogRepository runLogRepository;

    public JobManageService(ObjectProvider<JobRegistrar> registrarProvider,
                            SysJobRepository jobRepository,
                            SysJobRunLogRepository runLogRepository) {
        this.registrarProvider = registrarProvider;
        this.jobRepository = jobRepository;
        this.runLogRepository = runLogRepository;
    }

    /** 合并视图：注册表 + 表覆盖 + 最近执行。 */
    public List<JobVO> list() {
        JobRegistrar registrar = registrarProvider.getIfAvailable();
        List<JobVO> result = new ArrayList<>();
        if (registrar == null) {
            log.warn("[job-manage] 任务注册器不可用（engine=none？），列表为空");
            return result;
        }
        Map<String, SysJob> dbJobs = new LinkedHashMap<>();
        for (SysJob j : jobRepository.findAllByDeletedFalse()) {
            dbJobs.put(j.getJobKey(), j);
        }
        for (JobRegistrar.JobInfo info : registrar.views()) {
            JobVO vo = new JobVO();
            vo.setJobKey(info.getJobKey());
            vo.setJobName(info.getJobName());
            vo.setClassName(info.getClassName());
            vo.setCodeCron(info.getCodeCron());
            vo.setEnabled(info.isEnabled());
            SysJob db = dbJobs.get(info.getJobKey());
            if (db != null) {
                vo.setCron(db.getCron() == null || db.getCron().isEmpty() ? info.getCodeCron() : db.getCron());
                vo.setEnabled(db.getEnabled() == null || db.getEnabled());
                vo.setParams(parseParams(db.getParams()));
                vo.setDescription(db.getDescription());
                vo.setSource("DB");
            } else {
                vo.setCron(info.getCodeCron());
                vo.setParams(Collections.emptyMap());
                vo.setSource("CODE");
            }
            fillLastRun(vo, info.getJobKey());
            result.add(vo);
        }
        return result;
    }

    /** 保存配置（upsert by job_key）并立即生效。 */
    @Transactional(rollbackFor = Exception.class)
    public JobVO save(JobSaveRequest req) {
        JobRegistrar registrar = requireRegistrar();
        JobRegistrar.JobInfo matched = null;
        for (JobRegistrar.JobInfo info : registrar.views()) {
            if (req.getJobKey().equals(info.getJobKey())) {
                matched = info;
                break;
            }
        }
        if (matched == null) {
            throw BizException.of(GlobalErrorCode.NOT_FOUND, "任务不在注册表中: {}", req.getJobKey());
        }
        // 生效 cron：请求值 > 旧表值 > 代码默认
        String effectiveCron = req.getCron();
        boolean effectiveEnabled = req.getEnabled() == null || req.getEnabled();
        SysJob job = jobRepository.findByJobKeyAndDeletedFalse(req.getJobKey()).orElse(null);
        if (job == null) {
            job = new SysJob();
            job.setJobKey(req.getJobKey());
        }
        if (effectiveCron == null || effectiveCron.isEmpty()) {
            effectiveCron = job.getCron() == null || job.getCron().isEmpty()
                    ? matched.getCodeCron() : job.getCron();
        }
        job.setJobName(matched.getJobName());
        job.setClassName(matched.getClassName());
        job.setCron(effectiveCron);
        job.setEnabled(effectiveEnabled);
        job.setParams(req.getParams() == null || req.getParams().isEmpty()
                ? null : JsonUtils.toJson(req.getParams()));
        job.setDescription(req.getDescription());
        job = jobRepository.save(job);
        // 即时生效：cron/启停/参数全量重读
        registrar.apply(req.getJobKey(), effectiveCron, effectiveEnabled);
        return toVO(matched, job);
    }

    /** 启停：读现有覆盖（无则取代码默认），更新并立即生效。 */
    @Transactional(rollbackFor = Exception.class)
    public JobVO setEnabled(String jobKey, boolean enabled) {
        JobRegistrar registrar = requireRegistrar();
        JobRegistrar.JobInfo matched = findInRegistry(registrar, jobKey);
        if (matched == null) {
            throw BizException.of(GlobalErrorCode.NOT_FOUND, "任务不在注册表中: {}", jobKey);
        }
        SysJob job = jobRepository.findByJobKeyAndDeletedFalse(jobKey).orElse(null);
        if (job == null) {
            job = new SysJob();
            job.setJobKey(jobKey);
            job.setJobName(matched.getJobName());
            job.setClassName(matched.getClassName());
            job.setCron(matched.getCodeCron());
        }
        job.setEnabled(enabled);
        job = jobRepository.save(job);
        String cron = job.getCron() == null || job.getCron().isEmpty() ? matched.getCodeCron() : job.getCron();
        registrar.apply(jobKey, cron, enabled);
        return toVO(matched, job);
    }

    /** 立即触发一次。 */
    public void trigger(String jobKey) {
        JobRegistrar registrar = requireRegistrar();
        if (!registrar.triggerNow(jobKey)) {
            throw BizException.of(GlobalErrorCode.NOT_FOUND, "任务不在注册表中: {}", jobKey);
        }
    }

    /** 近期执行日志（1 基分页）。 */
    public PageResult<SysJobRunLog> runLog(String jobKey, PageParam pageParam) {
        int page = pageParam.getPageNo() == null ? 1 : Math.max(1, pageParam.getPageNo());
        int size = pageParam.getPageSize() == null ? 10 : pageParam.getPageSize();
        Page<SysJobRunLog> p = (size <= 0)
                ? new PageImpl<>(Collections.emptyList())
                : runLogRepository.findByJobKeyOrderByIdDesc(jobKey, PageRequest.of(page - 1, size));
        return PageResult.of(p.getContent(), p.getTotalElements(), page, size);
    }

    // ---------- 内部 ----------

    private JobRegistrar requireRegistrar() {
        JobRegistrar registrar = registrarProvider.getIfAvailable();
        if (registrar == null) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST,
                    "当前为外部调度引擎（engine=none），请在调度平台控制台管理任务");
        }
        return registrar;
    }

    private JobRegistrar.JobInfo findInRegistry(JobRegistrar registrar, String jobKey) {
        for (JobRegistrar.JobInfo info : registrar.views()) {
            if (jobKey.equals(info.getJobKey())) {
                return info;
            }
        }
        return null;
    }

    private void fillLastRun(JobVO vo, String jobKey) {
        try {
            Page<SysJobRunLog> last = runLogRepository.findByJobKeyOrderByIdDesc(
                    jobKey, PageRequest.of(0, 1));
            if (last.hasContent()) {
                SysJobRunLog log = last.getContent().get(0);
                vo.setLastRunTime(log.getStartTime());
                vo.setLastRunStatus(log.getStatus());
            }
        } catch (Exception e) {
            log.debug("[job-manage] 最近执行查询失败: {} reason={}", jobKey, e.getMessage());
        }
    }

    private JobVO toVO(JobRegistrar.JobInfo info, SysJob job) {
        JobVO vo = new JobVO();
        vo.setJobKey(job.getJobKey());
        vo.setJobName(info.getJobName());
        vo.setClassName(info.getClassName());
        vo.setCodeCron(info.getCodeCron());
        vo.setCron(job.getCron() == null || job.getCron().isEmpty() ? info.getCodeCron() : job.getCron());
        vo.setEnabled(job.getEnabled() == null || job.getEnabled());
        vo.setSource("DB");
        vo.setParams(parseParams(job.getParams()));
        vo.setDescription(job.getDescription());
        fillLastRun(vo, job.getJobKey());
        return vo;
    }

    private Map<String, String> parseParams(String json) {
        if (json == null || json.isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            Map<String, Object> raw = JsonUtils.toMap(json);
            Map<String, String> params = new LinkedHashMap<>();
            raw.forEach((k, v) -> params.put(k, v == null ? "" : String.valueOf(v)));
            return params;
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }
}
