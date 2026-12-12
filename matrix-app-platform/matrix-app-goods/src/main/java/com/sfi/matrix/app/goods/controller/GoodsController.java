package com.sfi.matrix.app.goods.controller;

import com.sfi.matrix.app.goods.constant.GoodsConstants;
import com.sfi.matrix.app.goods.dto.GoodsAggregateSaveDto;
import com.sfi.matrix.app.goods.dto.GoodsDetailVO;
import com.sfi.matrix.app.goods.entity.Goods;
import com.sfi.matrix.app.goods.service.GoodsService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 商品/服务接口：列表/删除走 CRUD 骨架，保存与详情走聚合编排。
 *
 * @author lianghang
 */
@RequirePerm(GoodsConstants.PERM_GOODS_READ)
@CrudPerm(list = GoodsConstants.PERM_GOODS_READ, get = GoodsConstants.PERM_GOODS_READ,
        save = GoodsConstants.PERM_GOODS_WRITE, delete = GoodsConstants.PERM_GOODS_WRITE)
@RestController
@RequestMapping("/api/goods/goods")
public class GoodsController extends BaseCrudController<Goods, GoodsAggregateSaveDto, GoodsService> {

    public GoodsController(GoodsService service, SearchExecutor searchExecutor) {
        super(service, Goods.class, searchExecutor);
    }

    /** 聚合详情：一次返回 SPU + 封面 + 规格 + 属性 + SKU + 内容块。 */
    @GetMapping("/detail")
    public R<GoodsDetailVO> detail(@RequestParam Long id) {
        return R.ok(service.getDetail(id));
    }

    /** 聚合保存：一个请求编排 SPU 与全部子表，单事务落库。 */
    @Override
    @OperateLog(module = "商品服务", operation = "保存商品")
    @PostMapping("/save")
    public R<Goods> save(@Valid @RequestBody GoodsAggregateSaveDto dto) {
        return R.ok(service.saveAggregate(dto));
    }

    @Override
    @OperateLog(module = "商品服务", operation = "删除商品")
    @PostMapping("/delete")
    public R<Void> delete(@Valid @RequestBody IdRequest req) {
        return super.delete(req);
    }
}
