package com.sfi.matrix.app.goods.service;

import com.sfi.matrix.app.goods.entity.GoodsSpec;
import com.sfi.matrix.app.goods.repository.GoodsSpecRepository;
import com.sfi.matrix.boot.core.identity.LoginContext;
import com.sfi.matrix.boot.data.jpa.service.BaseService;
import org.springframework.stereotype.Service;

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
}
