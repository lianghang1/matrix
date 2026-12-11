package com.sfi.matrix.app.goods.dto;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 订单锁定请求：下单或改数量，targetQty 为目标锁定量。
 *
 * @author lianghang
 */
public class StockReserveDto {
    @NotNull(message = "订单号不能为空")
    private String orderNo;
    @NotNull(message = "SKU 不能为空")
    private Long skuId;
    @NotNull(message = "仓库不能为空")
    private Long warehouseId;
    @NotNull(message = "目标锁定量不能为空")
    private BigDecimal targetQty;

    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }

    public Long getSkuId() { return skuId; }
    public void setSkuId(Long skuId) { this.skuId = skuId; }

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public BigDecimal getTargetQty() { return targetQty; }
    public void setTargetQty(BigDecimal targetQty) { this.targetQty = targetQty; }
}
