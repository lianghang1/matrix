package com.sfi.matrix.app.goods.service;

import com.sfi.matrix.app.goods.dto.GoodsAttrSaveDto;
import com.sfi.matrix.app.goods.entity.GoodsAttr;
import com.sfi.matrix.app.goods.repository.GoodsAttrRepository;
import com.sfi.matrix.boot.core.identity.LoginContext;
import com.sfi.matrix.boot.data.jpa.service.BaseService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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

    /** 某商品/服务的全部属性。 */
    public List<GoodsAttr> listByGoods(Long goodsId) {
        return attrRepository.findByGoodsIdOrderBySortNoAsc(goodsId);
    }

    /** 按商品全量替换属性：先逻辑删除旧属性再写入本次属性。 */
    @Transactional(rollbackFor = Exception.class)
    public void replaceByGoods(Long goodsId, List<GoodsAttrSaveDto> dtos) {
        for (GoodsAttr old : attrRepository.findByGoodsIdOrderBySortNoAsc(goodsId)) {
            delete(old.getId());
        }
        if (dtos != null) {
            for (GoodsAttrSaveDto dto : dtos) {
                GoodsAttr attr = new GoodsAttr();
                attr.setGoodsId(goodsId);
                attr.setAttrName(dto.getAttrName());
                attr.setAttrValue(dto.getAttrValue());
                attr.setSortNo(dto.getSortNo());
                save(attr);
            }
        }
    }
}
