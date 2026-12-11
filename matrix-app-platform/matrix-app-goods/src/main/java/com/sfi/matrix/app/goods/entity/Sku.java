package com.sfi.matrix.app.goods.entity;

import com.sfi.matrix.boot.data.jpa.entity.TenantLogicDeleteEntity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * 商品 SKU：规格组合 + 条码 + 价格 + 图片，库存挂 SKU。
 * 参照 litemall goods_product / mall sku_stock；规格组合由前端笛卡尔积生成，后端只保存。
 *
 * @author lianghang
 */
@Entity
@Table(name = "go_sku")
public class Sku extends TenantLogicDeleteEntity {

    /** 所属商品ID */
    @Column(name = "goods_id")
    private Long goodsId;

    /** 规格组合值，按序拼接，如 "红,16G"；无规格商品为 null（单 SKU） */
    @Column(name = "spec_values")
    private String specValues;

    /** SKU 编码/条码 */
    @Column(name = "sku_code")
    private String skuCode;

    /** 售价（成交价取此值） */
    @Column(name = "price")
    private java.math.BigDecimal price;

    /** 图片 */
    @Column(name = "pic_url")
    private String picUrl;

    /** 状态：1 启用 0 停用 */
    @Column(name = "status")
    private Integer status;

    public Long getGoodsId() { return goodsId; }
    public void setGoodsId(Long goodsId) { this.goodsId = goodsId; }

    public String getSpecValues() { return specValues; }
    public void setSpecValues(String specValues) { this.specValues = specValues; }

    public String getSkuCode() { return skuCode; }
    public void setSkuCode(String skuCode) { this.skuCode = skuCode; }

    public java.math.BigDecimal getPrice() { return price; }
    public void setPrice(java.math.BigDecimal price) { this.price = price; }

    public String getPicUrl() { return picUrl; }
    public void setPicUrl(String picUrl) { this.picUrl = picUrl; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
