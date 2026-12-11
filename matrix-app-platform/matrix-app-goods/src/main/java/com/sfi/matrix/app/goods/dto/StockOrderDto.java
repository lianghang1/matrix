package com.sfi.matrix.app.goods.dto;

import javax.validation.constraints.NotNull;

/**
 * 订单库存动作请求：核销、取消、退款共用，只按订单号 + SKU 定位预占单。
 *
 * @author lianghang
 */
public class StockOrderDto {
    @NotNull(message = "订单号不能为空")
    private String orderNo;
    @NotNull(message = "SKU 不能为空")
    private Long skuId;

    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }

    public Long getSkuId() { return skuId; }
    public void setSkuId(Long skuId) { this.skuId = skuId; }
}
