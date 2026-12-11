package com.sfi.matrix.app.goods.controller;

import com.sfi.matrix.app.goods.constant.GoodsConstants;
import com.sfi.matrix.app.goods.dto.GoodsSpecSaveDto;
import com.sfi.matrix.app.goods.entity.GoodsSpec;
import com.sfi.matrix.app.goods.service.GoodsSpecService;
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
 * 商品规格项接口：标准 CRUD。
 *
 * @author lianghang
 */
@RequirePerm(GoodsConstants.PERM_GOODS_READ)
@CrudPerm(list = GoodsConstants.PERM_GOODS_READ, get = GoodsConstants.PERM_GOODS_READ,
        save = GoodsConstants.PERM_GOODS_WRITE, delete = GoodsConstants.PERM_GOODS_WRITE)
@RestController
@RequestMapping("/api/goods/spec")
public class GoodsSpecController extends BaseCrudController<GoodsSpec, GoodsSpecSaveDto, GoodsSpecService> {

    public GoodsSpecController(GoodsSpecService service, SearchExecutor searchExecutor) {
        super(service, GoodsSpec.class, searchExecutor);
    }

    @Override
    @OperateLog(module = "商品规格", operation = "保存规格")
    @PostMapping("/save")
    public R<GoodsSpec> save(@Valid @RequestBody GoodsSpecSaveDto dto) {
        return super.save(dto);
    }

    @Override
    @OperateLog(module = "商品规格", operation = "删除规格")
    @PostMapping("/delete")
    public R<Void> delete(@Valid @RequestBody IdRequest req) {
        return super.delete(req);
    }
}
