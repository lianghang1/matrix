package com.sfi.matrix.app.goods.controller;

import com.sfi.matrix.app.goods.constant.GoodsConstants;
import com.sfi.matrix.app.goods.dto.StockActionDto;
import com.sfi.matrix.app.goods.dto.StockOutboundBatchDto;
import com.sfi.matrix.app.goods.entity.Stock;
import com.sfi.matrix.app.goods.entity.StockFlow;
import com.sfi.matrix.app.goods.repository.StockFlowRepository;
import com.sfi.matrix.app.goods.repository.StockRepository;
import com.sfi.matrix.app.goods.service.StockService;
import com.sfi.matrix.boot.core.annotation.OperateLog;
import com.sfi.matrix.boot.core.result.R;
import com.sfi.matrix.boot.data.search.query.SearchExecutor;
import com.sfi.matrix.boot.web.security.permission.RequirePerm;
import cn.zhxu.bs.util.MapBuilder;
import cn.zhxu.bs.util.MapUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.ArrayList;
import java.util.List;

/**
 * 库存接口：查询走协议门面，写动作（入库/锁定/解锁/出库/还原/损益）显式端点。
 *
 * @author lianghang
 */
@RequirePerm(GoodsConstants.PERM_GOODS_READ)
@RestController
@RequestMapping("/api/goods/stock")
public class StockController {

    private final StockService stockService;
    private final StockRepository stockRepository;
    private final StockFlowRepository flowRepository;
    private final SearchExecutor searchExecutor;

    public StockController(StockService stockService, StockRepository stockRepository,
                           StockFlowRepository flowRepository, SearchExecutor searchExecutor) {
        this.stockService = stockService;
        this.stockRepository = stockRepository;
        this.flowRepository = flowRepository;
        this.searchExecutor = searchExecutor;
    }

    /** 库存台账分页（协议查询）。 */
    @GetMapping("/list")
    public R<?> list(HttpServletRequest request) {
        MapBuilder params = MapUtils.flatBuilder(request.getParameterMap());
        return R.ok(searchExecutor.page(Stock.class, params));
    }

    /** 库存流水分页（协议查询）。 */
    @GetMapping("/flow")
    public R<?> flow(HttpServletRequest request) {
        MapBuilder params = MapUtils.flatBuilder(request.getParameterMap());
        return R.ok(searchExecutor.page(StockFlow.class, params));
    }

    @PostMapping("/inbound")
    @OperateLog(module = "库存", operation = "入库")
    @RequirePerm(GoodsConstants.PERM_GOODS_WRITE)
    public R<Void> inbound(@Valid @RequestBody StockActionDto dto) {
        stockService.inbound(dto.getSkuId(), dto.getWarehouseId(), dto.getQuantity(),
                dto.getBizNo(), idem(dto, "in"));
        return R.ok();
    }

    @PostMapping("/lock")
    @OperateLog(module = "库存", operation = "锁定")
    @RequirePerm(GoodsConstants.PERM_GOODS_WRITE)
    public R<Void> lock(@Valid @RequestBody StockActionDto dto) {
        stockService.lock(dto.getSkuId(), dto.getWarehouseId(), dto.getQuantity(),
                dto.getBizNo(), idem(dto, "lock"));
        return R.ok();
    }

    @PostMapping("/unlock")
    @OperateLog(module = "库存", operation = "解锁")
    @RequirePerm(GoodsConstants.PERM_GOODS_WRITE)
    public R<Void> unlock(@Valid @RequestBody StockActionDto dto) {
        stockService.unlock(dto.getSkuId(), dto.getWarehouseId(), dto.getQuantity(),
                dto.getBizNo(), idem(dto, "unlock"));
        return R.ok();
    }

    @PostMapping("/outbound")
    @OperateLog(module = "库存", operation = "结算出库")
    @RequirePerm(GoodsConstants.PERM_GOODS_WRITE)
    public R<Void> outbound(@Valid @RequestBody StockActionDto dto) {
        stockService.outbound(dto.getSkuId(), dto.getWarehouseId(), dto.getQuantity(),
                dto.getBizNo(), idem(dto, "out"));
        return R.ok();
    }

    @PostMapping("/outbound-direct")
    @OperateLog(module = "库存", operation = "手动发货")
    @RequirePerm(GoodsConstants.PERM_GOODS_WRITE)
    public R<Void> outboundDirect(@Valid @RequestBody StockActionDto dto) {
        stockService.outboundDirect(dto.getSkuId(), dto.getWarehouseId(), dto.getQuantity(),
                dto.getBizNo(), idem(dto, "outdirect"));
        return R.ok();
    }

    @PostMapping("/restore")
    @OperateLog(module = "库存", operation = "退货还原")
    @RequirePerm(GoodsConstants.PERM_GOODS_WRITE)
    public R<Void> restore(@Valid @RequestBody StockActionDto dto) {
        stockService.restore(dto.getSkuId(), dto.getWarehouseId(), dto.getQuantity(),
                dto.getBizNo(), idem(dto, "restore"));
        return R.ok();
    }

    @PostMapping("/adjust")
    @OperateLog(module = "库存", operation = "损益调整")
    @RequirePerm(GoodsConstants.PERM_GOODS_WRITE)
    public R<Void> adjust(@Valid @RequestBody StockActionDto dto) {
        stockService.adjust(dto.getSkuId(), dto.getWarehouseId(), dto.getQuantity(),
                dto.getBizNo(), idem(dto, "adjust"));
        return R.ok();
    }

    /** 批量核销出库（供订单结算调用，按 SKU 排序防死锁）。 */
    @PostMapping("/outbound-batch")
    @OperateLog(module = "库存", operation = "批量出库")
    @RequirePerm(GoodsConstants.PERM_GOODS_WRITE)
    public R<Void> outboundBatch(@Valid @RequestBody StockOutboundBatchDto dto) {
        List<StockService.OutboundItem> items = new ArrayList<>();
        for (StockOutboundBatchDto.Item item : dto.getItems()) {
            String key = item.getIdemKey() != null && !item.getIdemKey().isEmpty()
                    ? item.getIdemKey()
                    : buildIdem(item.getBizNo(), "out", item.getSkuId());
            items.add(new StockService.OutboundItem(item.getSkuId(), item.getWarehouseId(),
                    item.getQuantity(), item.getBizNo(), key));
        }
        stockService.outboundBatch(items);
        return R.ok();
    }

    /** 幂等键：显式传入优先，否则按 bizNo + 动作 + sku 生成。 */
    private static String idem(StockActionDto dto, String action) {
        if (dto.getIdemKey() != null && !dto.getIdemKey().isEmpty()) {
            return dto.getIdemKey();
        }
        return buildIdem(dto.getBizNo(), action, dto.getSkuId());
    }

    private static String buildIdem(String bizNo, String action, Long skuId) {
        return (bizNo == null || bizNo.isEmpty() ? "AUTO" : bizNo) + ":" + action + ":" + skuId;
    }
}
