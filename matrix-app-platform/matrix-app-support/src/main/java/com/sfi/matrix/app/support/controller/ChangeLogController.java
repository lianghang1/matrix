package com.sfi.matrix.app.support.controller;

import com.sfi.matrix.app.support.constant.SupportConstants;
import com.sfi.matrix.app.support.dto.ChangeLogVO;
import com.sfi.matrix.app.support.entity.SysChangeLog;
import com.sfi.matrix.app.support.service.ChangeLogService;
import com.sfi.matrix.boot.core.exception.BizException;
import com.sfi.matrix.boot.core.result.PageResult;
import com.sfi.matrix.boot.core.result.R;
import com.sfi.matrix.boot.core.util.PageParams;
import com.sfi.matrix.boot.data.query.QueryUtilsX;
import com.sfi.matrix.boot.web.security.permission.RequirePerm;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

/**
 * 数据变更痕迹查询：分页列表（QueryUtilsX 通路②）+ 单条详情。
 *
 * <p>只读接口，q 参数遵循通路②协议：{@code EQ_tableName=sys_config&CN_recordId=xx&
 * GE_occurredAt=...&pageNum=1&pageSize=20}。默认按 occurredAt 倒序由前端传 sort 参数。</p>
 *
 * @author lianghang
 */
@RequirePerm(SupportConstants.PERM_CHANGE_LOG)
@RestController
@RequestMapping("/api/change-log")
public class ChangeLogController {

    private final ChangeLogService changeLogService;

    public ChangeLogController(ChangeLogService changeLogService) {
        this.changeLogService = changeLogService;
    }

    /** 痕迹列表（1 基分页，QueryUtilsX 通路②） */
    @GetMapping("/list")
    public R<PageResult<ChangeLogVO>> list(HttpServletRequest request) {
        PageResult<SysChangeLog> page = QueryUtilsX.queryPage(
                QueryUtilsX.parse(request.getParameterMap()),
                PageParams.of(request), SysChangeLog.class);
        return R.ok(changeLogService.toVoPage(page));
    }

    /** 单条详情（含字段级 diff） */
    @GetMapping("/{id}")
    public R<ChangeLogVO> get(@PathVariable("id") Long id) {
        ChangeLogVO vo = changeLogService.get(id);
        if (vo == null) {
            throw new BizException("痕迹不存在");
        }
        return R.ok(vo);
    }
}
