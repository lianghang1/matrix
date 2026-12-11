package com.sfi.matrix.app.goods.service;

import com.sfi.matrix.app.goods.entity.GoodsCategory;
import com.sfi.matrix.app.goods.repository.GoodsCategoryRepository;
import com.sfi.matrix.boot.core.exception.BizException;
import com.sfi.matrix.boot.core.exception.GlobalErrorCode;
import com.sfi.matrix.boot.core.identity.LoginContext;
import com.sfi.matrix.boot.data.jpa.service.BaseService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 商品分类服务：两级树，编码同级唯一。
 *
 * @author lianghang
 */
@Service
public class GoodsCategoryService extends BaseService<GoodsCategory> {

    private final GoodsCategoryRepository categoryRepository;

    public GoodsCategoryService(GoodsCategoryRepository categoryRepository) {
        super(categoryRepository);
        this.categoryRepository = categoryRepository;
    }

    @Override
    public GoodsCategory save(GoodsCategory category) {
        if (category.getTenantId() == null || category.getTenantId().isEmpty()) {
            category.setTenantId(LoginContext.currentTenantId());
        }
        if (category.getCategoryCode() == null || category.getCategoryCode().trim().isEmpty()) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "分类编码不能为空");
        }
        List<GoodsCategory> siblings = category.getParentId() == null
                ? categoryRepository.findByParentIdIsNullOrderBySortNoAsc()
                : categoryRepository.findByParentIdOrderBySortNoAsc(category.getParentId());
        boolean dup = siblings.stream().anyMatch(s -> category.getCategoryCode().equals(s.getCategoryCode())
                && !category.getCategoryCode().equals(s.getId()) && !java.util.Objects.equals(s.getId(), category.getId()));
        if (dup) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "同级下分类编码已存在：" + category.getCategoryCode());
        }
        if (category.getStatus() == null) {
            category.setStatus(1);
        }
        return categoryRepository.save(category);
    }

    /** 分类树：全部节点平铺返回（根到叶），前端按 parentId 自行组装。 */
    public List<GoodsCategory> tree() {
        return categoryRepository.findAll();
    }
}
