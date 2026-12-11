package com.sfi.matrix.app.goods.dto;

import java.math.BigDecimal;

/**
 * SKU 新增/修改请求。
 *
 * @author lianghang
 */
public class SkuSaveDto {
    private Long id;
    private Long goodsId;
    private String specValues;
    private String skuCode;
    private BigDecimal price;
    private String picUrl;
    private Integer status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getGoodsId() { return goodsId; }
    public void setGoodsId(Long goodsId) { this.goodsId = goodsId; }
    public String getSpecValues() { return specValues; }
    public void setSpecValues(String specValues) { this.specValues = specValues; }
    public String getSkuCode() { return skuCode; }
    public void setSkuCode(String skuCode) { this.skuCode = skuCode; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public String getPicUrl() { return picUrl; }
    public void setPicUrl(String picUrl) { this.picUrl = picUrl; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
