package com.sfi.matrix.app.support.controller;

import cn.zhxu.bs.util.MapBuilder;
import cn.zhxu.bs.util.MapUtils;
import com.sfi.matrix.app.support.constant.SupportConstants;
import com.sfi.matrix.app.support.dto.ChangeLogVO;
import com.sfi.matrix.app.support.entity.SysChangeLog;
import com.sfi.matrix.app.support.service.ChangeLogService;
import com.sfi.matrix.boot.core.exception.BizException;
import com.sfi.matrix.boot.core.result.PageResult;
import com.sfi.matrix.boot.core.result.R;
import com.sfi.matrix.boot.data.search.query.SearchExecutor;
import com.sfi.matrix.boot.web.security.permission.RequirePerm;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 数据变更痕迹查询：分页列表 + 单条详情 + 记录历史。
 *
 * @author lianghang
 */
@RequirePerm(SupportConstants.PERM_CHANGE_LOG)
@RestController
@RequestMapping("/api/change-log")
public class ChangeLogController {

    private final ChangeLogService changeLogService;
    private final SearchExecutor searchExecutor;

    public ChangeLogController(ChangeLogService changeLogService, SearchExecutor searchExecutor) {
        this.changeLogService = changeLogService;
        this.searchExecutor = searchExecutor;
    }

    @GetMapping("/list")
    public R<PageResult<ChangeLogVO>> list(HttpServletRequest request) {
        MapBuilder params = MapUtils.flatBuilder(request.getParameterMap());
        PageResult<SysChangeLog> page = searchExecutor.page(SysChangeLog.class, params);
        return R.ok(changeLogService.toVoPage(page));
    }

    @GetMapping("/history")
    public R<List<ChangeLogVO>> history(@RequestParam("tableName") String tableName,
                                        @RequestParam("recordId") String recordId) {
        if (tableName == null || tableName.isEmpty() || recordId == null || recordId.isEmpty()) {
            throw new BizException("tableName 与 recordId 不能为空");
        }
        MapBuilder params = MapUtils.builder()
                .put("tableName", tableName)
                .put("recordId", recordId);
        return R.ok(changeLogService.history(params));
    }

    @GetMapping("/{id}")
    public R<ChangeLogVO> get(@PathVariable("id") Long id) {
        ChangeLogVO vo = changeLogService.get(id);
        if (vo == null) {
            throw new BizException("痕迹不存在");
        }
        return R.ok(vo);
    }
}
