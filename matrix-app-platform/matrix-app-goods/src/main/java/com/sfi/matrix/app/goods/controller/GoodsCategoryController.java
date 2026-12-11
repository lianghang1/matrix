package com.sfi.matrix.app.goods.controller;

import com.sfi.matrix.app.goods.constant.GoodsConstants;
import com.sfi.matrix.app.goods.dto.GoodsCategorySaveDto;
import com.sfi.matrix.app.goods.entity.GoodsCategory;
import com.sfi.matrix.app.goods.service.GoodsCategoryService;
import com.sfi.matrix.boot.core.annotation.OperateLog;
import com.sfi.matrix.boot.core.request.IdRequest;
import com.sfi.matrix.boot.core.result.R;
import com.sfi.matrix.boot.data.search.query.SearchExecutor;
import com.sfi.matrix.boot.web.crud.BaseCrudController;
import com.sfi.matrix.boot.web.security.permission.CrudPerm;
import com.sfi.matrix.boot.web.security.permission.RequirePerm;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/**
 * 商品分类接口：标准 CRUD + 分类树。
 *
 * @author lianghang
 */
@RequirePerm(GoodsConstants.PERM_GOODS_READ)
@CrudPerm(list = GoodsConstants.PERM_GOODS_READ, get = GoodsConstants.PERM_GOODS_READ,
        save = GoodsConstants.PERM_GOODS_WRITE, delete = GoodsConstants.PERM_GOODS_WRITE)
@RestController
@RequestMapping("/api/goods/category")
public class GoodsCategoryController extends BaseCrudController<GoodsCategory, GoodsCategorySaveDto, GoodsCategoryService> {

    public GoodsCategoryController(GoodsCategoryService service, SearchExecutor searchExecutor) {
        super(service, GoodsCategory.class, searchExecutor);
    }

    @Override
    @OperateLog(module = "商品分类", operation = "保存分类")
    @PostMapping("/save")
    public R<GoodsCategory> save(@Valid @RequestBody GoodsCategorySaveDto dto) {
        return super.save(dto);
    }

    @Override
    @OperateLog(module = "商品分类", operation = "删除分类")
    @PostMapping("/delete")
    public R<Void> delete(@Valid @RequestBody IdRequest req) {
        return super.delete(req);
    }

    /** 分类树：全部节点平铺，前端按 parentId 组装。 */
    @GetMapping("/tree")
    public R<List<GoodsCategory>> tree() {
        return R.ok(service.tree());
    }
}
