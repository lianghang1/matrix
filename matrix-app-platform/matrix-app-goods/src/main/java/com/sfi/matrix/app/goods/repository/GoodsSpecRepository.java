package com.sfi.matrix.app.goods.repository;

import com.sfi.matrix.app.goods.entity.GoodsSpec;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 商品规格项 Repository。
 *
 * @author lianghang
 */
@Repository
public interface GoodsSpecRepository extends JpaRepository<GoodsSpec, Long>, JpaSpecificationExecutor<GoodsSpec> {

    List<GoodsSpec> findByGoodsIdOrderBySortNoAsc(Long goodsId);

    void deleteByGoodsId(Long goodsId);
}
