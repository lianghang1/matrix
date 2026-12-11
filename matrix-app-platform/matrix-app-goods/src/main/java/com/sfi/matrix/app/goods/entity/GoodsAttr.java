package com.sfi.matrix.app.goods.entity;

import com.sfi.matrix.boot.data.jpa.entity.TenantLogicDeleteEntity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * 商品/服务属性参数：属性名+属性值，仅展示不参与 SKU。
 * 服务的扩展属性即存本表（不用 JSON），商品的基本参数也存这里。
 * 参照 litemall attribute / mall productAttribute 的「基本属性」。
 *
 * @author lianghang
 */
@Entity
@Table(name = "go_goods_attr")
public class GoodsAttr extends TenantLogicDeleteEntity {

    /** 所属商品/服务ID */
    @Column(name = "goods_id")
    private Long goodsId;

    /** 属性名，如 材质/服务时长/是否需预约 */
    @Column(name = "attr_name")
    private String attrName;

    /** 属性值，如 实木/60分钟/是 */
    @Column(name = "attr_value")
    private String attrValue;

    /** 排序号 */
    @Column(name = "sort_no")
    private Integer sortNo;

    public Long getGoodsId() { return goodsId; }
    public void setGoodsId(Long goodsId) { this.goodsId = goodsId; }

    public String getAttrName() { return attrName; }
    public void setAttrName(String attrName) { this.attrName = attrName; }

    public String getAttrValue() { return attrValue; }
    public void setAttrValue(String attrValue) { this.attrValue = attrValue; }

    public Integer getSortNo() { return sortNo; }
    public void setSortNo(Integer sortNo) { this.sortNo = sortNo; }
}
