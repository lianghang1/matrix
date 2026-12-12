package com.sfi.matrix.app.goods.service;

import com.sfi.matrix.app.goods.dto.SkuSaveDto;
import com.sfi.matrix.app.goods.entity.Sku;
import com.sfi.matrix.app.goods.repository.SkuRepository;
import com.sfi.matrix.boot.core.exception.BizException;
import com.sfi.matrix.boot.core.exception.GlobalErrorCode;
import com.sfi.matrix.boot.core.identity.LoginContext;
import com.sfi.matrix.boot.data.jpa.service.BaseService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

    /**
     * 按商品聚合保存 SKU：带 id 的更新、无 id 的新增、本次未带的旧 SKU 逻辑删除。
     * 库存台账与预占单挂 sku_id，故旧 SKU 一律软删不物理删；并校验 id 不可跨商品。
     */
    @Transactional(rollbackFor = Exception.class)
    public void diffSave(Long goodsId, List<SkuSaveDto> dtos) {
        Map<Long, Sku> existing = new HashMap<>();
        for (Sku s : skuRepository.findByGoodsId(goodsId)) {
            existing.put(s.getId(), s);
        }
        Set<Long> keepIds = new HashSet<>();
        if (dtos != null) {
            for (SkuSaveDto dto : dtos) {
                Sku sku;
                if (dto.getId() != null) {
                    sku = existing.get(dto.getId());
                    if (sku == null) {
                        throw BizException.of(GlobalErrorCode.BAD_REQUEST, "SKU 不属于该商品：" + dto.getId());
                    }
                } else {
                    sku = new Sku();
                    sku.setGoodsId(goodsId);
                }
                sku.setSpecValues(dto.getSpecValues());
                sku.setSkuCode(dto.getSkuCode());
                sku.setPrice(dto.getPrice());
                sku.setPicUrl(dto.getPicUrl());
                sku.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
                save(sku);
                if (sku.getId() != null) {
                    keepIds.add(sku.getId());
                }
            }
        }
        for (Sku s : existing.values()) {
            if (!keepIds.contains(s.getId())) {
                delete(s.getId());
            }
        }
    }
}
