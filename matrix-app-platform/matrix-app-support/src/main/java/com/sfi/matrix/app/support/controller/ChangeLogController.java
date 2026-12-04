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
import com.sfi.matrix.boot.data.query.filter.QueryFilterX;
import com.sfi.matrix.boot.web.security.permission.RequirePerm;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

import java.util.List;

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

    /**
     * 某条记录的全量变更历史（不分页，按时间+id 升序）——供演变时间线与快照回溯。
     *
     * <p>固定按 tableName + recordId 联合定位（不同表记录 ID 可能撞号），
     * 不接受前端任意过滤条件，避免全表扫描。</p>
     */
    @GetMapping("/history")
    public R<List<ChangeLogVO>> history(@RequestParam("tableName") String tableName,
                                        @RequestParam("recordId") String recordId) {
        if (tableName == null || tableName.isEmpty() || recordId == null || recordId.isEmpty()) {
            throw new BizException("tableName 与 recordId 不能为空");
        }
        java.util.Map<String, String[]> params = new java.util.HashMap<>();
        params.put("EQ_tableName", new String[]{tableName});
        params.put("EQ_recordId", new String[]{recordId});
        List<QueryFilterX> filters = QueryUtilsX.parse(params);
        return R.ok(changeLogService.history(filters));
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
