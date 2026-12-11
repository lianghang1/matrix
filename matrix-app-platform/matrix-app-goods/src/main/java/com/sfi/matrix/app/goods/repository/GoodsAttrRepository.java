package com.sfi.matrix.app.goods.repository;

import com.sfi.matrix.app.goods.entity.GoodsAttr;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 商品/服务属性 Repository。
 *
 * @author lianghang
 */
@Repository
public interface GoodsAttrRepository extends JpaRepository<GoodsAttr, Long>, JpaSpecificationExecutor<GoodsAttr> {

    List<GoodsAttr> findByGoodsIdOrderBySortNoAsc(Long goodsId);

    void deleteByGoodsId(Long goodsId);
}
