package com.sfi.matrix.app.goods.service;

import com.sfi.matrix.app.goods.constant.GoodsConstants;
import com.sfi.matrix.app.goods.dto.GoodsAggregateSaveDto;
import com.sfi.matrix.app.goods.dto.GoodsDetailVO;
import com.sfi.matrix.app.goods.entity.Goods;
import com.sfi.matrix.app.goods.repository.GoodsRepository;
import com.sfi.matrix.app.support.dto.FileDTO;
import com.sfi.matrix.app.support.service.file.FileService;
import com.sfi.matrix.boot.core.exception.BizException;
import com.sfi.matrix.boot.core.exception.GlobalErrorCode;
import com.sfi.matrix.boot.core.identity.LoginContext;
import com.sfi.matrix.boot.data.jpa.service.BaseService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * 商品/服务 SPU 服务：编码唯一、类型默认 GOODS、状态默认上架；
 * 并提供聚合保存（单事务编排子表）与聚合详情装配。
 *
 * @author lianghang
 */
@Service
public class GoodsService extends BaseService<Goods> {

    private final GoodsRepository goodsRepository;
    private final GoodsSpecService specService;
    private final GoodsAttrService attrService;
    private final SkuService skuService;
    private final GoodsBlockService blockService;
    private final FileService fileService;

    public GoodsService(GoodsRepository goodsRepository, GoodsSpecService specService,
                        GoodsAttrService attrService, SkuService skuService,
                        GoodsBlockService blockService, FileService fileService) {
        super(goodsRepository);
        this.goodsRepository = goodsRepository;
        this.specService = specService;
        this.attrService = attrService;
        this.skuService = skuService;
        this.blockService = blockService;
        this.fileService = fileService;
    }

    @Override
    public Goods save(Goods goods) {
        if (goods.getTenantId() == null || goods.getTenantId().isEmpty()) {
            goods.setTenantId(LoginContext.currentTenantId());
        }
        if (goods.getGoodsCode() == null || goods.getGoodsCode().trim().isEmpty()) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "商品编码不能为空");
        }
        Optional<Goods> exists = goodsRepository.findByGoodsCode(goods.getGoodsCode());
        if (exists.isPresent() && !exists.get().getId().equals(goods.getId())) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "商品编码已存在：" + goods.getGoodsCode());
        }
        if (goods.getGoodsType() == null) {
            goods.setGoodsType(GoodsConstants.GOODS_TYPE_GOODS);
        }
        if (!GoodsConstants.GOODS_TYPE_GOODS.equals(goods.getGoodsType())
                && !GoodsConstants.GOODS_TYPE_SERVICE.equals(goods.getGoodsType())) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "商品类型只能是 GOODS 或 SERVICE");
        }
        if (goods.getStatus() == null) {
            goods.setStatus(1);
        }
        return goodsRepository.save(goods);
    }

    /** 聚合保存：SPU upsert + 子表单事务编排；子表的 goodsId 一律以 SPU 为准。 */
    @Transactional(rollbackFor = Exception.class)
    public Goods saveAggregate(GoodsAggregateSaveDto dto) {
        Goods goods = new Goods();
        goods.setId(dto.getId());
        goods.setGoodsType(dto.getGoodsType());
        goods.setCoverFileId(dto.getCoverFileId());
        goods.setGoodsCode(dto.getGoodsCode());
        goods.setGoodsName(dto.getGoodsName());
        goods.setCategoryId(dto.getCategoryId());
        goods.setUnit(dto.getUnit());
        goods.setBarcode(dto.getBarcode());
        goods.setSpec(dto.getSpec());
        goods.setPrice(dto.getPrice());
        goods.setCostPrice(dto.getCostPrice());
        goods.setStatus(dto.getStatus());
        goods.setSortNo(dto.getSortNo());
        goods.setRemark(dto.getRemark());
        goods = save(goods);

        Long goodsId = goods.getId();
        specService.replaceByGoods(goodsId, dto.getSpecs());
        attrService.replaceByGoods(goodsId, dto.getAttrs());
        skuService.diffSave(goodsId, dto.getSkus());
        blockService.replaceByGoods(goodsId, dto.getBlocks());
        return goods;
    }

    /** 聚合详情：一次装配 SPU、封面地址、规格、属性、SKU、内容块。 */
    @Transactional(readOnly = true)
    public GoodsDetailVO getDetail(Long goodsId) {
        Goods goods = get(goodsId);
        if (goods == null) {
            throw BizException.of(GlobalErrorCode.NOT_FOUND, "商品不存在：" + goodsId);
        }
        GoodsDetailVO vo = new GoodsDetailVO();
        vo.setGoods(goods);

        if (goods.getCoverFileId() != null) {
            FileDTO file = fileOf(goods.getCoverFileId());
            if (file != null) {
                vo.setCoverUrl(file.getUrl());
                vo.setCoverThumbUrl(file.getThumbUrl());
            }
        }
        vo.setSpecs(specService.listByGoods(goodsId));
        vo.setAttrs(attrService.listByGoods(goodsId));
        vo.setSkus(skuService.listByGoods(goodsId));
        vo.setBlocks(blockService.listByGoods(goodsId));
        return vo;
    }

    /** 单个封面文件查询失败时返回 null，仅使封面无地址，不影响详情其余部分。 */
    private FileDTO fileOf(Long fileId) {
        try {
            return fileService.get(fileId);
        } catch (BizException e) {
            return null;
        }
    }
}
