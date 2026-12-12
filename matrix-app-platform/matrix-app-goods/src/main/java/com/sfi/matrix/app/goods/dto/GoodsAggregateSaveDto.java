package com.sfi.matrix.app.goods.dto;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.util.List;

/**
 * 商品聚合保存请求：一次提交 SPU 及其规格、属性、SKU、内容块，由服务端单事务编排。
 *
 * @author lianghang
 */
public class GoodsAggregateSaveDto {

    // ==================== SPU ====================
    private Long id;
    private String goodsType;
    private Long coverFileId;
    @NotBlank(message = "商品编码不能为空")
    private String goodsCode;
    @NotBlank(message = "商品名称不能为空")
    private String goodsName;
    private Long categoryId;
    private String unit;
    private String barcode;
    private String spec;
    private BigDecimal price;
    private BigDecimal costPrice;
    private Integer status;
    private Integer sortNo;
    private String remark;

    // ==================== 子表 ====================
    @Valid
    private List<GoodsSpecSaveDto> specs;
    @Valid
    private List<GoodsAttrSaveDto> attrs;
    @Valid
    private List<SkuSaveDto> skus;
    @Valid
    private List<GoodsBlockSaveDto> blocks;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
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
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public BigDecimal getCostPrice() { return costPrice; }
    public void setCostPrice(BigDecimal costPrice) { this.costPrice = costPrice; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public Integer getSortNo() { return sortNo; }
    public void setSortNo(Integer sortNo) { this.sortNo = sortNo; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public List<GoodsSpecSaveDto> getSpecs() { return specs; }
    public void setSpecs(List<GoodsSpecSaveDto> specs) { this.specs = specs; }
    public List<GoodsAttrSaveDto> getAttrs() { return attrs; }
    public void setAttrs(List<GoodsAttrSaveDto> attrs) { this.attrs = attrs; }
    public List<SkuSaveDto> getSkus() { return skus; }
    public void setSkus(List<SkuSaveDto> skus) { this.skus = skus; }
    public List<GoodsBlockSaveDto> getBlocks() { return blocks; }
    public void setBlocks(List<GoodsBlockSaveDto> blocks) { this.blocks = blocks; }
}
