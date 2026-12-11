package com.sfi.matrix.app.goods.service;

import com.sfi.matrix.app.goods.constant.GoodsConstants;
import com.sfi.matrix.app.goods.entity.Goods;
import com.sfi.matrix.app.goods.repository.GoodsRepository;
import com.sfi.matrix.boot.core.exception.BizException;
import com.sfi.matrix.boot.core.exception.GlobalErrorCode;
import com.sfi.matrix.boot.core.identity.LoginContext;
import com.sfi.matrix.boot.data.jpa.service.BaseService;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * 商品/服务 SPU 服务：编码唯一、类型默认 GOODS、状态默认上架。
 *
 * @author lianghang
 */
@Service
public class GoodsService extends BaseService<Goods> {

    private final GoodsRepository goodsRepository;

    public GoodsService(GoodsRepository goodsRepository) {
        super(goodsRepository);
        this.goodsRepository = goodsRepository;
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
}
