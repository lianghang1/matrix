package com.sfi.matrix.app.goods.controller;

import com.sfi.matrix.app.goods.constant.GoodsConstants;
import com.sfi.matrix.app.goods.dto.SkuSaveDto;
import com.sfi.matrix.app.goods.entity.Sku;
import com.sfi.matrix.app.goods.service.SkuService;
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
 * SKU 接口：标准 CRUD。
 *
 * @author lianghang
 */
@RequirePerm(GoodsConstants.PERM_GOODS_READ)
@CrudPerm(list = GoodsConstants.PERM_GOODS_READ, get = GoodsConstants.PERM_GOODS_READ,
        save = GoodsConstants.PERM_GOODS_WRITE, delete = GoodsConstants.PERM_GOODS_WRITE)
@RestController
@RequestMapping("/api/goods/sku")
public class SkuController extends BaseCrudController<Sku, SkuSaveDto, SkuService> {

    public SkuController(SkuService service, SearchExecutor searchExecutor) {
        super(service, Sku.class, searchExecutor);
    }

    @Override
    @OperateLog(module = "商品SKU", operation = "保存SKU")
    @PostMapping("/save")
    public R<Sku> save(@Valid @RequestBody SkuSaveDto dto) {
        return super.save(dto);
    }

    @Override
    @OperateLog(module = "商品SKU", operation = "删除SKU")
    @PostMapping("/delete")
    public R<Void> delete(@Valid @RequestBody IdRequest req) {
        return super.delete(req);
    }
}
