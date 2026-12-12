package com.sfi.matrix.app.goods.service;

import com.sfi.matrix.app.goods.dto.GoodsSpecSaveDto;
import com.sfi.matrix.app.goods.entity.GoodsSpec;
import com.sfi.matrix.app.goods.repository.GoodsSpecRepository;
import com.sfi.matrix.boot.core.identity.LoginContext;
import com.sfi.matrix.boot.data.jpa.service.BaseService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 商品规格项服务：规格生成后仅允许改图片（由 controller 约束），此处只做通用保存。
 *
 * @author lianghang
 */
@Service
public class GoodsSpecService extends BaseService<GoodsSpec> {

    private final GoodsSpecRepository specRepository;

    public GoodsSpecService(GoodsSpecRepository specRepository) {
        super(specRepository);
        this.specRepository = specRepository;
    }

    @Override
    public GoodsSpec save(GoodsSpec spec) {
        if (spec.getTenantId() == null || spec.getTenantId().isEmpty()) {
            spec.setTenantId(LoginContext.currentTenantId());
        }
        return specRepository.save(spec);
    }

    /** 某商品的全部规格项。 */
    public List<GoodsSpec> listByGoods(Long goodsId) {
        return specRepository.findByGoodsIdOrderBySortNoAsc(goodsId);
    }

    /** 全量替换某商品的规格项：旧记录逻辑删除后写入本次内容。 */
    @Transactional(rollbackFor = Exception.class)
    public void replaceByGoods(Long goodsId, List<GoodsSpecSaveDto> dtos) {
        for (GoodsSpec old : specRepository.findByGoodsIdOrderBySortNoAsc(goodsId)) {
            delete(old.getId());
        }
        if (dtos != null) {
            for (GoodsSpecSaveDto dto : dtos) {
                GoodsSpec spec = new GoodsSpec();
                spec.setGoodsId(goodsId);
                spec.setSpecName(dto.getSpecName());
                spec.setSpecValue(dto.getSpecValue());
                spec.setPicUrl(dto.getPicUrl());
                spec.setSortNo(dto.getSortNo());
                save(spec);
            }
        }
    }
}
