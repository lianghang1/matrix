package com.sfi.matrix.app.goods.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 内容块新增/修改请求：content 为与 type 对应的固定结构对象。
 *
 * @author lianghang
 */
public class GoodsBlockSaveDto {

    private Long id;

    @NotNull(message = "商品ID不能为空")
    private Long goodsId;

    @NotBlank(message = "展示位置不能为空")
    private String scene;

    @NotBlank(message = "内容类型不能为空")
    private String type;

    /** 与 type 对应的正文对象：IMAGE/VIDEO/TEXT/HTML 各有固定字段 */
    @NotNull(message = "正文内容不能为空")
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
