package com.sfi.matrix.app.goods.dto;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 批量核销请求：按订单号 + SKU 定位各自的预占单，整批一个事务。
 *
 * @author lianghang
 */
public class StockConfirmBatchDto {
    @NotNull(message = "明细不能为空")
    private List<Item> items;

    public List<Item> getItems() { return items; }
    public void setItems(List<Item> items) { this.items = items; }

    /** 单条核销明细。 */
    public static class Item {
        @NotNull(message = "订单号不能为空")
        private String orderNo;
        @NotNull(message = "SKU 不能为空")
        private Long skuId;

        public String getOrderNo() { return orderNo; }
        public void setOrderNo(String orderNo) { this.orderNo = orderNo; }

        public Long getSkuId() { return skuId; }
        public void setSkuId(Long skuId) { this.skuId = skuId; }
    }
}
