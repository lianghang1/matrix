package com.sfi.matrix.app.goods.repository;

import com.sfi.matrix.app.goods.entity.GoodsCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 商品分类 Repository。租户/逻辑删除由 @Filter 全局处理。
 *
 * @author lianghang
 */
@Repository
public interface GoodsCategoryRepository extends JpaRepository<GoodsCategory, Long>, JpaSpecificationExecutor<GoodsCategory> {

    List<GoodsCategory> findByParentIdOrderBySortNoAsc(Long parentId);

    List<GoodsCategory> findByParentIdIsNullOrderBySortNoAsc();
}
