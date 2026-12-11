package com.sfi.matrix.app.goods.dto;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

/**
 * 批量核销出库请求。
 *
 * @author lianghang
 */
public class StockOutboundBatchDto {
    @NotNull(message = "明细不能为空")
    private List<Item> items;

    public List<Item> getItems() { return items; }
    public void setItems(List<Item> items) { this.items = items; }

    /** 单条出库明细。 */
    public static class Item {
        private Long skuId;
        private Long warehouseId;
        private BigDecimal quantity;
        private String bizNo;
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
}
