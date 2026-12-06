package com.sfi.matrix.app.iam.controller;

import cn.zhxu.bs.util.MapBuilder;
import cn.zhxu.bs.util.MapUtils;
import com.sfi.matrix.app.iam.constant.IamConstants;
import com.sfi.matrix.app.iam.entity.SysLoginLog;
import com.sfi.matrix.app.iam.entity.SysOperateLog;
import com.sfi.matrix.boot.core.result.PageResult;
import com.sfi.matrix.boot.core.result.R;
import com.sfi.matrix.boot.data.search.query.SearchExecutor;
import com.sfi.matrix.boot.web.security.permission.RequirePerm;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

/**
 * 审计日志查询：登录日志与操作日志双实体，各走 BS 通路分页。
 *
 * @author lianghang
 */
@RequirePerm(IamConstants.PERM_AUDIT)
@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final SearchExecutor searchExecutor;

    public AuditController(SearchExecutor searchExecutor) {
        this.searchExecutor = searchExecutor;
    }

    @GetMapping("/login-logs")
    public R<PageResult<SysLoginLog>> loginLogs(HttpServletRequest request) {
        MapBuilder params = MapUtils.flatBuilder(request.getParameterMap());
        return R.ok(searchExecutor.page(SysLoginLog.class, params));
    }

    @GetMapping("/operate-logs")
    public R<PageResult<SysOperateLog>> operateLogs(HttpServletRequest request) {
        MapBuilder params = MapUtils.flatBuilder(request.getParameterMap());
        return R.ok(searchExecutor.page(SysOperateLog.class, params));
    }
}
