package com.sfi.matrix.app.goods.dto;

/**
 * 内容块返回对象：content 已按 type 还原为固定结构对象，文件 id 已注入可访问地址。
 *
 * @author lianghang
 */
public class GoodsBlockVO {

    private Long id;
    private Long goodsId;
    /** 展示位置：GALLERY / DETAIL */
    private String scene;
    /** 内容类型：IMAGE / VIDEO / TEXT / HTML */
    private String type;
    /** 固定结构的正文对象 */
    private Object content;
    private Integer sortNo;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getGoodsId() { return goodsId; }
    public void setGoodsId(Long goodsId) { this.goodsId = goodsId; }

    public String getScene() { return scene; }
    public void setScene(String scene) { this.scene = scene; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public Object getContent() { return content; }
    public void setContent(Object content) { this.content = content; }

    public Integer getSortNo() { return sortNo; }
    public void setSortNo(Integer sortNo) { this.sortNo = sortNo; }
}
