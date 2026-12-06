package com.sfi.matrix.app.cemetery.controller;

import com.sfi.matrix.app.cemetery.CemeteryConstants;
import com.sfi.matrix.boot.web.security.permission.CrudPerm;
import com.sfi.matrix.boot.web.security.permission.RequirePerm;
import com.sfi.matrix.app.cemetery.dto.AreaMoveDto;
import com.sfi.matrix.app.cemetery.dto.AreaSaveDto;
import com.sfi.matrix.app.cemetery.entity.CemeteryArea;
import com.sfi.matrix.app.cemetery.service.CemeteryAreaService;
import com.sfi.matrix.boot.core.annotation.OperateLog;
import com.sfi.matrix.boot.core.request.IdRequest;
import com.sfi.matrix.boot.core.result.R;
import com.sfi.matrix.boot.web.crud.BaseCrudController;
import com.sfi.matrix.boot.data.search.query.SearchExecutor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/**
 * 墓区接口：标准 CRUD 由 {@link BaseCrudController} 提供（/list /get /save /delete），
 * 树查询 /tree 与移动 /move 为特化端点。墓区 save 在 Service 覆盖中自动算 level/fullPath。
 *
 * @author lianghang
 */
@RequirePerm(CemeteryConstants.PERM_CEMETERY_READ)
@CrudPerm(list = CemeteryConstants.PERM_CEMETERY_READ, get = CemeteryConstants.PERM_CEMETERY_READ, save = CemeteryConstants.PERM_CEMETERY_WRITE, delete = CemeteryConstants.PERM_CEMETERY_WRITE)
@RestController
@RequestMapping("/api/cemetery/area")
public class CemeteryAreaController
        extends BaseCrudController<CemeteryArea, AreaSaveDto, CemeteryAreaService> {

    public CemeteryAreaController(CemeteryAreaService service, SearchExecutor searchExecutor) {
        super(service, CemeteryArea.class, searchExecutor);
    }

    @Override
    @OperateLog(module = "墓区管理", operation = "保存墓区")
    @RequirePerm(CemeteryConstants.PERM_CEMETERY_WRITE)
    @PostMapping("/save")
    public R<CemeteryArea> save(@Valid @RequestBody AreaSaveDto dto) {
        return super.save(dto);
    }

    @Override
    @OperateLog(module = "墓区管理", operation = "删除墓区")
    @RequirePerm(CemeteryConstants.PERM_CEMETERY_WRITE)
    @PostMapping("/delete")
    public R<Void> delete(@Valid @RequestBody IdRequest req) {
        return super.delete(req);
    }

    /** 墓区树：按 parentId 层级平铺（根到叶），前端自行组装树形。 */
    @GetMapping("/tree")
    public R<List<CemeteryArea>> tree() {
        return R.ok(service.tree());
    }

    /** 移动墓区到新父节点（级联刷新子树 level/fullPath，防环）。 */
    @OperateLog(module = "墓区管理", operation = "移动墓区")
    @RequirePerm(CemeteryConstants.PERM_CEMETERY_WRITE)
    @PostMapping("/move")
    public R<CemeteryArea> move(@Valid @RequestBody AreaMoveDto dto) {
        return R.ok(service.move(dto.getId(), dto.getNewParentId()));
    }
}
