package com.sfi.matrix.app.goods.service;

import com.sfi.matrix.app.goods.entity.GoodsAttr;
import com.sfi.matrix.app.goods.repository.GoodsAttrRepository;
import com.sfi.matrix.boot.core.identity.LoginContext;
import com.sfi.matrix.boot.data.jpa.service.BaseService;
import org.springframework.stereotype.Service;

/**
 * 商品/服务属性服务：服务的扩展属性也存这里。
 *
 * @author lianghang
 */
@Service
public class GoodsAttrService extends BaseService<GoodsAttr> {

    private final GoodsAttrRepository attrRepository;

    public GoodsAttrService(GoodsAttrRepository attrRepository) {
        super(attrRepository);
        this.attrRepository = attrRepository;
    }

    @Override
    public GoodsAttr save(GoodsAttr attr) {
        if (attr.getTenantId() == null || attr.getTenantId().isEmpty()) {
            attr.setTenantId(LoginContext.currentTenantId());
        }
        return attrRepository.save(attr);
    }
}
