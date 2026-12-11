package com.sfi.matrix.app.goods.dto;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 进销存单据请求：入库、出库、盘点共用，由端点区分动作。
 *
 * @author lianghang
 */
public class StockActionDto {
    @NotNull(message = "单据号不能为空")
    private String bizNo;
    @NotNull(message = "SKU 不能为空")
    private Long skuId;
    @NotNull(message = "仓库不能为空")
    private Long warehouseId;
    @NotNull(message = "数量不能为空")
    private BigDecimal quantity;

    public String getBizNo() { return bizNo; }
    public void setBizNo(String bizNo) { this.bizNo = bizNo; }

    public Long getSkuId() { return skuId; }
    public void setSkuId(Long skuId) { this.skuId = skuId; }

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
}
