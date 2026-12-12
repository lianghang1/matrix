package com.sfi.matrix.app.goods.entity;

import com.sfi.matrix.boot.data.jpa.entity.TenantLogicDeleteEntity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * 商品/服务 SPU：type 区分实物商品(Goods)与服务(Service)，服务无规格无库存。
 *
 * @author lianghang
 */
@Entity
@Table(name = "go_goods")
public class Goods extends TenantLogicDeleteEntity {

    /** GOODS 实物商品 / SERVICE 服务 */
    @Column(name = "goods_type")
    private String goodsType;

    /** 封面文件服务 id（读取时转可访问地址） */
    @Column(name = "cover_file_id")
    private Long coverFileId;

    /** 商品编码，租户内唯一 */
    @Column(name = "goods_code")
    private String goodsCode;

    /** 商品名称 */
    @Column(name = "goods_name")
    private String goodsName;

    /** 分类ID */
    @Column(name = "category_id")
    private Long categoryId;

    /** 单位：个/束/次 等 */
    @Column(name = "unit")
    private String unit;

    /** 条码（商品用） */
    @Column(name = "barcode")
    private String barcode;

    /** 规格描述（商品无多规格时用的单规格文本） */
    @Column(name = "spec")
    private String spec;

    /** 参考售价（展示用；实际成交价取 SKU） */
    @Column(name = "price")
    private java.math.BigDecimal price;

    /** 成本价 */
    @Column(name = "cost_price")
    private java.math.BigDecimal costPrice;

    /** 状态：1 上架 0 下架 */
    @Column(name = "status")
    private Integer status;

    /** 排序号 */
    @Column(name = "sort_no")
    private Integer sortNo;

    /** 备注 */
    @Column(name = "remark")
    private String remark;

    public String getGoodsType() { return goodsType; }
    public void setGoodsType(String goodsType) { this.goodsType = goodsType; }

    public Long getCoverFileId() { return coverFileId; }
    public void setCoverFileId(Long coverFileId) { this.coverFileId = coverFileId; }

    public String getGoodsCode() { return goodsCode; }
    public void setGoodsCode(String goodsCode) { this.goodsCode = goodsCode; }

    public String getGoodsName() { return goodsName; }
    public void setGoodsName(String goodsName) { this.goodsName = goodsName; }

    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }

    public String getSpec() { return spec; }
    public void setSpec(String spec) { this.spec = spec; }

    public java.math.BigDecimal getPrice() { return price; }
    public void setPrice(java.math.BigDecimal price) { this.price = price; }

    public java.math.BigDecimal getCostPrice() { return costPrice; }
    public void setCostPrice(java.math.BigDecimal costPrice) { this.costPrice = costPrice; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }

    public Integer getSortNo() { return sortNo; }
    public void setSortNo(Integer sortNo) { this.sortNo = sortNo; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
