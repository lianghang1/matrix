package com.sfi.matrix.app.goods.entity;

import com.sfi.matrix.boot.data.jpa.entity.TenantLogicDeleteEntity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * 商品分类：parentId 自关联支持两级分类。
 *
 * @author lianghang
 */
@Entity
@Table(name = "go_goods_category")
public class GoodsCategory extends TenantLogicDeleteEntity {

    /** 分类编码，同级唯一 */
    @Column(name = "category_code")
    private String categoryCode;

    /** 分类名称 */
    @Column(name = "category_name")
    private String categoryName;

    /** 上级分类ID，根分类为 null */
    @Column(name = "parent_id")
    private Long parentId;

    /** 排序号 */
    @Column(name = "sort_no")
    private Integer sortNo;

    /** 状态：1 启用 0 停用 */
    @Column(name = "status")
    private Integer status;

    public String getCategoryCode() { return categoryCode; }
    public void setCategoryCode(String categoryCode) { this.categoryCode = categoryCode; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }

    public Integer getSortNo() { return sortNo; }
    public void setSortNo(Integer sortNo) { this.sortNo = sortNo; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
