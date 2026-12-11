package com.sfi.matrix.app.goods.dto;

/**
 * 商品/服务属性新增/修改请求。
 *
 * @author lianghang
 */
public class GoodsAttrSaveDto {
    private Long id;
    private Long goodsId;
    private String attrName;
    private String attrValue;
    private Integer sortNo;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getGoodsId() { return goodsId; }
    public void setGoodsId(Long goodsId) { this.goodsId = goodsId; }
    public String getAttrName() { return attrName; }
    public void setAttrName(String attrName) { this.attrName = attrName; }
    public String getAttrValue() { return attrValue; }
    public void setAttrValue(String attrValue) { this.attrValue = attrValue; }
    public Integer getSortNo() { return sortNo; }
    public void setSortNo(Integer sortNo) { this.sortNo = sortNo; }
}
