package com.sfi.matrix.app.goods.controller;

import com.sfi.matrix.app.goods.constant.GoodsConstants;
import com.sfi.matrix.app.goods.dto.GoodsBlockSaveDto;
import com.sfi.matrix.app.goods.dto.GoodsBlockVO;
import com.sfi.matrix.app.goods.entity.GoodsBlock;
import com.sfi.matrix.app.goods.service.GoodsBlockService;
import com.sfi.matrix.boot.core.annotation.OperateLog;
import com.sfi.matrix.boot.core.request.IdRequest;
import com.sfi.matrix.boot.core.result.R;
import com.sfi.matrix.boot.data.search.query.SearchExecutor;
import com.sfi.matrix.boot.web.security.permission.RequirePerm;
import cn.zhxu.bs.util.MapBuilder;
import cn.zhxu.bs.util.MapUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.List;

/**
 * 商品内容块接口：管理端保存/删除，展示端按商品或展示位置读取固定结构正文。
 *
 * @author lianghang
 */
@RequirePerm(GoodsConstants.PERM_GOODS_READ)
@RestController
@RequestMapping("/api/goods/block")
public class GoodsBlockController {

    private final GoodsBlockService blockService;
    private final SearchExecutor searchExecutor;

    public GoodsBlockController(GoodsBlockService blockService, SearchExecutor searchExecutor) {
        this.blockService = blockService;
        this.searchExecutor = searchExecutor;
    }

    /** 按商品读取全部内容块，正文已还原为固定对象并注入文件地址。 */
    @GetMapping("/list")
    public R<List<GoodsBlockVO>> list(@RequestParam Long goodsId) {
        return R.ok(blockService.listByGoods(goodsId));
    }

    /** 按商品与展示位置读取：scene=GALLERY 或 DETAIL。 */
    @GetMapping("/by-scene")
    public R<List<GoodsBlockVO>> byScene(@RequestParam Long goodsId, @RequestParam String scene) {
        return R.ok(blockService.listByGoodsAndScene(goodsId, scene));
    }

    /** 管理端原始列表（含未解析的 content JSON），供后台检索。 */
    @GetMapping("/raw")
    public R<?> raw(HttpServletRequest request) {
        MapBuilder params = MapUtils.flatBuilder(request.getParameterMap());
        return R.ok(searchExecutor.page(GoodsBlock.class, params));
    }

    @PostMapping("/save")
    @OperateLog(module = "商品内容块", operation = "保存内容块")
    @RequirePerm(GoodsConstants.PERM_GOODS_WRITE)
    public R<GoodsBlock> save(@Valid @RequestBody GoodsBlockSaveDto dto) {
        return R.ok(blockService.saveDto(dto));
    }

    @PostMapping("/delete")
    @OperateLog(module = "商品内容块", operation = "删除内容块")
    @RequirePerm(GoodsConstants.PERM_GOODS_WRITE)
    public R<Void> delete(@Valid @RequestBody IdRequest req) {
        blockService.delete(req.getId());
        return R.ok();
    }
}
