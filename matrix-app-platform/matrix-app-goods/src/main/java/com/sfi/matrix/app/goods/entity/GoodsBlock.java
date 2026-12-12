package com.sfi.matrix.app.goods.entity;

import com.sfi.matrix.boot.data.jpa.entity.TenantLogicDeleteEntity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Lob;
import javax.persistence.Table;

/**
 * 商品内容块：scene 区分轮播图/信息介绍，type 区分正文形态，content 存对应结构的 JSON。
 * 商品与服务通用，不按是否含 SKU 区分。
 *
 * @author lianghang
 */
@Entity
@Table(name = "go_goods_block")
public class GoodsBlock extends TenantLogicDeleteEntity {

    /** 所属商品/服务ID */
    @Column(name = "goods_id")
    private Long goodsId;

    /** 展示位置：GALLERY 轮播图 / DETAIL 信息介绍 */
    @Column(name = "scene")
    private String scene;

    /** 内容类型：IMAGE / VIDEO / TEXT / HTML */
    @Column(name = "type")
    private String type;

    /** 正文 JSON，结构由 type 决定 */
    @Lob
    @Column(name = "content")
    private String content;

    /** 排序号 */
    @Column(name = "sort_no")
    private Integer sortNo;

    public Long getGoodsId() { return goodsId; }
    public void setGoodsId(Long goodsId) { this.goodsId = goodsId; }

    public String getScene() { return scene; }
    public void setScene(String scene) { this.scene = scene; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public Integer getSortNo() { return sortNo; }
    public void setSortNo(Integer sortNo) { this.sortNo = sortNo; }
}
