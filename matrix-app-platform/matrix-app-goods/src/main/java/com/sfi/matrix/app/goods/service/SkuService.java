package com.sfi.matrix.app.goods.service;

import com.sfi.matrix.app.goods.entity.Sku;
import com.sfi.matrix.app.goods.repository.SkuRepository;
import com.sfi.matrix.boot.core.identity.LoginContext;
import com.sfi.matrix.boot.data.jpa.service.BaseService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * SKU 服务：规格组合唯一（校验），库存由 StockService 单独维护。
 *
 * @author lianghang
 */
@Service
public class SkuService extends BaseService<Sku> {

    private final SkuRepository skuRepository;

    public SkuService(SkuRepository skuRepository) {
        super(skuRepository);
        this.skuRepository = skuRepository;
    }

    @Override
    public Sku save(Sku sku) {
        if (sku.getTenantId() == null || sku.getTenantId().isEmpty()) {
            sku.setTenantId(LoginContext.currentTenantId());
        }
        if (sku.getStatus() == null) {
            sku.setStatus(1);
        }
        return skuRepository.save(sku);
    }

    /** 某商品的全部 SKU。 */
    public List<Sku> listByGoods(Long goodsId) {
        return skuRepository.findByGoodsId(goodsId);
    }
}
