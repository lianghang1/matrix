package com.sfi.matrix.app.goods.dto;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 库存动作请求：入库/锁定/解锁/出库/还原/损益共用，动作由端点区分。
 *
 * @author lianghang
 */
public class StockActionDto {
    @NotNull(message = "SKU 不能为空")
    private Long skuId;
    @NotNull(message = "仓库不能为空")
    private Long warehouseId;
    @NotNull(message = "数量不能为空")
    private BigDecimal quantity;
    /** 业务单号（追溯用） */
    private String bizNo;
    /** 操作幂等键；不传时后端按 bizNo+动作+sku 生成 */
    private String idemKey;

    public Long getSkuId() { return skuId; }
    public void setSkuId(Long skuId) { this.skuId = skuId; }
    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public String getBizNo() { return bizNo; }
    public void setBizNo(String bizNo) { this.bizNo = bizNo; }
    public String getIdemKey() { return idemKey; }
    public void setIdemKey(String idemKey) { this.idemKey = idemKey; }
}
