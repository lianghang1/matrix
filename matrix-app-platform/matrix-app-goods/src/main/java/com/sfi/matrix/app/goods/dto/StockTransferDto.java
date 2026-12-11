package com.sfi.matrix.app.goods.dto;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 调拨单请求：源仓出、目标仓入。
 *
 * @author lianghang
 */
public class StockTransferDto {
    @NotNull(message = "单据号不能为空")
    private String bizNo;
    @NotNull(message = "SKU 不能为空")
    private Long skuId;
    @NotNull(message = "源仓不能为空")
    private Long fromWarehouseId;
    @NotNull(message = "目标仓不能为空")
    private Long toWarehouseId;
    @NotNull(message = "数量不能为空")
    private BigDecimal quantity;

    public String getBizNo() { return bizNo; }
    public void setBizNo(String bizNo) { this.bizNo = bizNo; }

    public Long getSkuId() { return skuId; }
    public void setSkuId(Long skuId) { this.skuId = skuId; }

    public Long getFromWarehouseId() { return fromWarehouseId; }
    public void setFromWarehouseId(Long fromWarehouseId) { this.fromWarehouseId = fromWarehouseId; }

    public Long getToWarehouseId() { return toWarehouseId; }
    public void setToWarehouseId(Long toWarehouseId) { this.toWarehouseId = toWarehouseId; }

    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
}
