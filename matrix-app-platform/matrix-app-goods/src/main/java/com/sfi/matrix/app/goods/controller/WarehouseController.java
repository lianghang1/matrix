package com.sfi.matrix.app.goods.controller;

import com.sfi.matrix.app.goods.constant.GoodsConstants;
import com.sfi.matrix.app.goods.dto.WarehouseSaveDto;
import com.sfi.matrix.app.goods.entity.Warehouse;
import com.sfi.matrix.app.goods.service.WarehouseService;
import com.sfi.matrix.boot.core.annotation.OperateLog;
import com.sfi.matrix.boot.core.request.IdRequest;
import com.sfi.matrix.boot.core.result.R;
import com.sfi.matrix.boot.data.search.query.SearchExecutor;
import com.sfi.matrix.boot.web.crud.BaseCrudController;
import com.sfi.matrix.boot.web.security.permission.CrudPerm;
import com.sfi.matrix.boot.web.security.permission.RequirePerm;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 仓库接口：标准 CRUD。
 *
 * @author lianghang
 */
@RequirePerm(GoodsConstants.PERM_GOODS_READ)
@CrudPerm(list = GoodsConstants.PERM_GOODS_READ, get = GoodsConstants.PERM_GOODS_READ,
        save = GoodsConstants.PERM_GOODS_WRITE, delete = GoodsConstants.PERM_GOODS_WRITE)
@RestController
@RequestMapping("/api/goods/warehouse")
public class WarehouseController extends BaseCrudController<Warehouse, WarehouseSaveDto, WarehouseService> {

    public WarehouseController(WarehouseService service, SearchExecutor searchExecutor) {
        super(service, Warehouse.class, searchExecutor);
    }

    @Override
    @OperateLog(module = "仓库", operation = "保存仓库")
    @PostMapping("/save")
    public R<Warehouse> save(@Valid @RequestBody WarehouseSaveDto dto) {
        return super.save(dto);
    }

    @Override
    @OperateLog(module = "仓库", operation = "删除仓库")
    @PostMapping("/delete")
    public R<Void> delete(@Valid @RequestBody IdRequest req) {
        return super.delete(req);
    }
}
