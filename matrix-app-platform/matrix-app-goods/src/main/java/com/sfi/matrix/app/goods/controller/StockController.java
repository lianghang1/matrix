package com.sfi.matrix.app.goods.controller;

import com.sfi.matrix.app.goods.constant.GoodsConstants;
import com.sfi.matrix.app.goods.dto.StockActionDto;
import com.sfi.matrix.app.goods.dto.StockConfirmBatchDto;
import com.sfi.matrix.app.goods.dto.StockOrderDto;
import com.sfi.matrix.app.goods.dto.StockReserveDto;
import com.sfi.matrix.app.goods.dto.StockTransferDto;
import com.sfi.matrix.app.goods.entity.Stock;
import com.sfi.matrix.app.goods.entity.StockFlow;
import com.sfi.matrix.app.goods.entity.StockReservation;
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
 * 库存接口：订单域按订单号操作预占单，进销存域按单据明细操作库存。
 *
 * @author lianghang
 */
@RequirePerm(GoodsConstants.PERM_GOODS_READ)
@RestController
@RequestMapping("/api/goods/stock")
public class StockController {

    private final StockService stockService;
    private final SearchExecutor searchExecutor;

    public StockController(StockService stockService, SearchExecutor searchExecutor) {
        this.stockService = stockService;
        this.searchExecutor = searchExecutor;
    }

    // ==================== 查询 ====================

    @GetMapping("/list")
    public R<?> list(HttpServletRequest request) {
        MapBuilder params = MapUtils.flatBuilder(request.getParameterMap());
        return R.ok(searchExecutor.page(Stock.class, params));
    }

    @GetMapping("/flow")
    public R<?> flow(HttpServletRequest request) {
        MapBuilder params = MapUtils.flatBuilder(request.getParameterMap());
        return R.ok(searchExecutor.page(StockFlow.class, params));
    }

    @GetMapping("/reservation/list")
    public R<?> reservationList(HttpServletRequest request) {
        MapBuilder params = MapUtils.flatBuilder(request.getParameterMap());
        return R.ok(searchExecutor.page(StockReservation.class, params));
    }

    // ==================== 订单域：按订单号定位预占单 ====================

    /** 下单或改数量：targetQty 为目标锁定量。 */
    @PostMapping("/reserve")
    @OperateLog(module = "库存", operation = "锁定/改量")
    @RequirePerm(GoodsConstants.PERM_GOODS_WRITE)
    public R<Void> reserve(@Valid @RequestBody StockReserveDto dto) {
        stockService.reserve(dto.getOrderNo(), dto.getSkuId(), dto.getWarehouseId(), dto.getTargetQty());
        return R.ok();
    }

    /** 结算核销：不传数量与库房，取预占单自身锁定量。 */
    @PostMapping("/confirm")
    @OperateLog(module = "库存", operation = "结算核销")
    @RequirePerm(GoodsConstants.PERM_GOODS_WRITE)
    public R<Void> confirm(@Valid @RequestBody StockOrderDto dto) {
        stockService.confirm(dto.getOrderNo(), dto.getSkuId());
        return R.ok();
    }

    /** 撤销核销：已核销订单退回未付款，实物回仓并重新锁定给该订单。 */
    @PostMapping("/unconfirm")
    @OperateLog(module = "库存", operation = "撤销核销")
    @RequirePerm(GoodsConstants.PERM_GOODS_WRITE)
    public R<Void> unconfirm(@Valid @RequestBody StockOrderDto dto) {
        stockService.unconfirm(dto.getOrderNo(), dto.getSkuId());
        return R.ok();
    }

    /** 取消订单：释放该订单在该 SKU 的全部锁定。 */
    @PostMapping("/cancel")
    @OperateLog(module = "库存", operation = "取消锁定")
    @RequirePerm(GoodsConstants.PERM_GOODS_WRITE)
    public R<Void> cancel(@Valid @RequestBody StockOrderDto dto) {
        stockService.cancel(dto.getOrderNo(), dto.getSkuId());
        return R.ok();
    }

    /** 退款还原：已核销订单退款，货回原仓。 */
    @PostMapping("/refund")
    @OperateLog(module = "库存", operation = "退款还原")
    @RequirePerm(GoodsConstants.PERM_GOODS_WRITE)
    public R<Void> refund(@Valid @RequestBody StockOrderDto dto) {
        stockService.refund(dto.getOrderNo(), dto.getSkuId());
        return R.ok();
    }

    /** 批量核销：整批一个事务。 */
    @PostMapping("/confirm-batch")
    @OperateLog(module = "库存", operation = "批量核销")
    @RequirePerm(GoodsConstants.PERM_GOODS_WRITE)
    public R<Void> confirmBatch(@Valid @RequestBody StockConfirmBatchDto dto) {
        List<StockService.ConfirmItem> items = new ArrayList<>();
        for (StockConfirmBatchDto.Item item : dto.getItems()) {
            items.add(new StockService.ConfirmItem(item.getOrderNo(), item.getSkuId()));
        }
        stockService.confirmBatch(items);
        return R.ok();
    }

    // ==================== 进销存域：独立单据 ====================

    /** 入库单。 */
    @PostMapping("/inbound")
    @OperateLog(module = "库存", operation = "入库单")
    @RequirePerm(GoodsConstants.PERM_GOODS_WRITE)
    public R<Void> inbound(@Valid @RequestBody StockActionDto dto) {
        stockService.inbound(dto.getBizNo(), dto.getSkuId(), dto.getWarehouseId(), dto.getQuantity());
        return R.ok();
    }

    /** 出库单：只扣可售量，不碰订单锁定。 */
    @PostMapping("/outbound")
    @OperateLog(module = "库存", operation = "出库单")
    @RequirePerm(GoodsConstants.PERM_GOODS_WRITE)
    public R<Void> outbound(@Valid @RequestBody StockActionDto dto) {
        stockService.outbound(dto.getBizNo(), dto.getSkuId(), dto.getWarehouseId(), dto.getQuantity());
        return R.ok();
    }

    /** 调拨单：源仓出、目标仓入。 */
    @PostMapping("/transfer")
    @OperateLog(module = "库存", operation = "调拨单")
    @RequirePerm(GoodsConstants.PERM_GOODS_WRITE)
    public R<Void> transfer(@Valid @RequestBody StockTransferDto dto) {
        stockService.transfer(dto.getBizNo(), dto.getSkuId(),
                dto.getFromWarehouseId(), dto.getToWarehouseId(), dto.getQuantity());
        return R.ok();
    }

    /** 盘点单：quantity 传实盘数量。 */
    @PostMapping("/check")
    @OperateLog(module = "库存", operation = "盘点单")
    @RequirePerm(GoodsConstants.PERM_GOODS_WRITE)
    public R<Void> check(@Valid @RequestBody StockActionDto dto) {
        stockService.check(dto.getBizNo(), dto.getSkuId(), dto.getWarehouseId(), dto.getQuantity());
        return R.ok();
    }
}
