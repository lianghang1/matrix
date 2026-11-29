package com.sfi.matrix.app.cemetery.controller;

import com.sfi.matrix.app.cemetery.CemeteryConstants;
import com.sfi.matrix.boot.starter.security.permission.RequirePerm;
import com.sfi.matrix.app.cemetery.dto.TombInitDto;
import com.sfi.matrix.app.cemetery.dto.TombSaveDto;
import com.sfi.matrix.app.cemetery.entity.Tomb;
import com.sfi.matrix.app.cemetery.service.TombService;
import com.sfi.matrix.boot.common.annotation.OperateLog;
import com.sfi.matrix.boot.common.request.IdRequest;
import com.sfi.matrix.boot.common.result.R;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/**
 * 墓位接口：初始化（业务动作，不接基类）+ 查询。
 *
 * @author lianghang
 */
@RequirePerm(CemeteryConstants.PERM_CEMETERY_READ)
@RestController
@RequestMapping("/api/cemetery/tomb")
public class TombController {

    private final TombService tombService;

    public TombController(TombService tombService) {
        this.tombService = tombService;
    }

    /** 初始化墓位：批量把空格位建成墓位，生成编号快照。 */
    @OperateLog(module = "墓位管理", operation = "初始化墓位")
    @RequirePerm(CemeteryConstants.PERM_CEMETERY_WRITE)
    @PostMapping("/init")
    public R<Integer> init(@Valid @RequestBody TombInitDto dto) {
        return R.ok(tombService.initialize(dto.getCellIds(), dto.getHoles(), dto.getSalePrice()));
    }

    /** 某墓区下全部墓位。 */
    @GetMapping("/list")
    public R<List<Tomb>> list(@RequestParam Long areaId) {
        return R.ok(tombService.listByArea(areaId));
    }

    /** 某墓区下按状态查墓位。 */
    @GetMapping("/by-status")
    public R<List<Tomb>> byStatus(@RequestParam Long areaId, @RequestParam String status) {
        return R.ok(tombService.listByAreaAndStatus(areaId, status));
    }

    /** 修改墓位：仅穴位数与售价可改（编号/路径/状态快照不动）。 */
    @OperateLog(module = "墓位管理", operation = "修改墓位")
    @RequirePerm(CemeteryConstants.PERM_CEMETERY_WRITE)
    @PostMapping("/save")
    public R<Tomb> save(@Valid @RequestBody TombSaveDto dto) {
        return R.ok(tombService.update(dto.getId(), dto.getHoles(), dto.getSalePrice()));
    }

    /** 删除墓位：仅初始化态可删，且回退来源格位为空闲。 */
    @OperateLog(module = "墓位管理", operation = "删除墓位")
    @RequirePerm(CemeteryConstants.PERM_CEMETERY_WRITE)
    @PostMapping("/delete")
    public R<Void> delete(@Valid @RequestBody IdRequest req) {
        tombService.delete(req.getId());
        return R.ok();
    }
}
