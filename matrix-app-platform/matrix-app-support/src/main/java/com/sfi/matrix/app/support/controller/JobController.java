package com.sfi.matrix.app.support.controller;

import com.sfi.matrix.app.support.constant.SupportConstants;
import com.sfi.matrix.app.support.dto.JobSaveRequest;
import com.sfi.matrix.app.support.dto.JobVO;
import com.sfi.matrix.app.support.entity.SysJobRunLog;
import com.sfi.matrix.app.support.service.JobManageService;
import com.sfi.matrix.boot.core.result.PageResult;
import com.sfi.matrix.boot.core.result.R;
import com.sfi.matrix.boot.core.util.PageParams;
import com.sfi.matrix.boot.web.security.permission.RequirePerm;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.List;

/**
 * 定时任务管理接口：任务清单（注册表+表覆盖）、配置、启停、立即触发、执行日志。
 *
 * <p>查询从 request 直接提取参数（run-log 走 PageParams），写操作 POST + JSON DTO。
 * 任务清单以代码注册表为准，无需播种；engine=none 时写动作返回友好提示。</p>
 *
 * @author lianghang
 */
@RequirePerm(SupportConstants.PERM_JOB)
@RestController
@RequestMapping("/api/job")
public class JobController {

    private final JobManageService jobManageService;

    public JobController(JobManageService jobManageService) {
        this.jobManageService = jobManageService;
    }

    /** 任务列表（含生效 cron、来源、最近执行） */
    @GetMapping("/list")
    public R<List<JobVO>> list() {
        return R.ok(jobManageService.list());
    }

    /** 近期执行日志（1 基分页，?jobKey=xxx&pageNum=1&pageSize=20） */
    @GetMapping("/run-log")
    public R<PageResult<SysJobRunLog>> runLog(HttpServletRequest request) {
        String jobKey = request.getParameter("jobKey");
        return R.ok(jobManageService.runLog(jobKey, PageParams.of(request)));
    }

    /** 保存配置并立即生效 */
    @RequirePerm(SupportConstants.PERM_JOB_SAVE)
    @PostMapping("/save")
    public R<JobVO> save(@Valid @RequestBody JobSaveRequest req) {
        return R.ok(jobManageService.save(req));
    }

    /** 启用/停用 */
    @RequirePerm(SupportConstants.PERM_JOB_SAVE)
    @PostMapping("/enable")
    public R<JobVO> enable(@Valid @RequestBody EnableRequest req) {
        return R.ok(jobManageService.setEnabled(req.getJobKey(), true));
    }

    @RequirePerm(SupportConstants.PERM_JOB_SAVE)
    @PostMapping("/disable")
    public R<JobVO> disable(@Valid @RequestBody EnableRequest req) {
        return R.ok(jobManageService.setEnabled(req.getJobKey(), false));
    }

    /** 立即触发一次 */
    @RequirePerm(SupportConstants.PERM_JOB_SAVE)
    @PostMapping("/trigger")
    public R<Integer> trigger(@Valid @RequestBody JobKeyRequest req) {
        jobManageService.trigger(req.getJobKey());
        return R.ok(1);
    }

    // ---------- 简单请求 DTO ----------

    public static class JobKeyRequest {
        private String jobKey;

        public String getJobKey() {
            return jobKey;
        }

        public void setJobKey(String jobKey) {
            this.jobKey = jobKey;
        }
    }

    public static class EnableRequest extends JobKeyRequest {
    }
}
