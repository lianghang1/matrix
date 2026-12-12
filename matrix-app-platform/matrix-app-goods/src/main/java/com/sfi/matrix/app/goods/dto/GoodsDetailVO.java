package com.sfi.matrix.app.goods.dto;

import com.sfi.matrix.app.goods.entity.Goods;
import com.sfi.matrix.app.goods.entity.GoodsAttr;
import com.sfi.matrix.app.goods.entity.GoodsSpec;
import com.sfi.matrix.app.goods.entity.Sku;

import java.util.List;

/**
 * 商品详情聚合返回：一次带出 SPU、封面地址、规格、属性、SKU、内容块。
 *
 * @author lianghang
 */
public class GoodsDetailVO {

    /** 商品 SPU 主体 */
    private Goods goods;
    /** 封面可访问地址（由封面文件 id 转换，查不到文件为空） */
    private String coverUrl;
    /** 封面缩略图地址 */
    private String coverThumbUrl;
    private List<GoodsSpec> specs;
    private List<GoodsAttr> attrs;
    private List<Sku> skus;
    private List<GoodsBlockVO> blocks;

    public Goods getGoods() { return goods; }
    public void setGoods(Goods goods) { this.goods = goods; }
    public String getCoverUrl() { return coverUrl; }
    public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }
    public String getCoverThumbUrl() { return coverThumbUrl; }
    public void setCoverThumbUrl(String coverThumbUrl) { this.coverThumbUrl = coverThumbUrl; }
    public List<GoodsSpec> getSpecs() { return specs; }
    public void setSpecs(List<GoodsSpec> specs) { this.specs = specs; }
    public List<GoodsAttr> getAttrs() { return attrs; }
    public void setAttrs(List<GoodsAttr> attrs) { this.attrs = attrs; }
    public List<Sku> getSkus() { return skus; }
    public void setSkus(List<Sku> skus) { this.skus = skus; }
    public List<GoodsBlockVO> getBlocks() { return blocks; }
    public void setBlocks(List<GoodsBlockVO> blocks) { this.blocks = blocks; }
}
