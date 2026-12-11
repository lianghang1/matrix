package com.sfi.matrix.app.goods.entity;

import com.sfi.matrix.boot.data.jpa.entity.TenantLogicDeleteEntity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * 商品销售规格项：规格名+规格值，仅实物商品有，用于生成 SKU 组合。
 * 参照 litemall specification：规格生成后不可编辑（仅改图片），避免打断 SKU 与历史订单对应。
 *
 * @author lianghang
 */
@Entity
@Table(name = "go_goods_spec")
public class GoodsSpec extends TenantLogicDeleteEntity {

    /** 所属商品ID */
    @Column(name = "goods_id")
    private Long goodsId;

    /** 规格名，如 颜色/尺寸 */
    @Column(name = "spec_name")
    private String specName;

    /** 规格值，如 红/16G */
    @Column(name = "spec_value")
    private String specValue;

    /** 规格图片 */
    @Column(name = "pic_url")
    private String picUrl;

    /** 排序号 */
    @Column(name = "sort_no")
    private Integer sortNo;

    public Long getGoodsId() { return goodsId; }
    public void setGoodsId(Long goodsId) { this.goodsId = goodsId; }

    public String getSpecName() { return specName; }
    public void setSpecName(String specName) { this.specName = specName; }

    public String getSpecValue() { return specValue; }
    public void setSpecValue(String specValue) { this.specValue = specValue; }

    public String getPicUrl() { return picUrl; }
    public void setPicUrl(String picUrl) { this.picUrl = picUrl; }

    public Integer getSortNo() { return sortNo; }
    public void setSortNo(Integer sortNo) { this.sortNo = sortNo; }
}
