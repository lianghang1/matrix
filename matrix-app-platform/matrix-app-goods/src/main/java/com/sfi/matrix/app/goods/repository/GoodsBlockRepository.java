package com.sfi.matrix.app.goods.repository;

import com.sfi.matrix.app.goods.entity.GoodsBlock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 商品内容块 Repository。
 *
 * @author lianghang
 */
@Repository
public interface GoodsBlockRepository extends JpaRepository<GoodsBlock, Long>, JpaSpecificationExecutor<GoodsBlock> {

    List<GoodsBlock> findByGoodsIdOrderBySceneAscSortNoAsc(Long goodsId);

    List<GoodsBlock> findByGoodsIdAndSceneOrderBySortNoAsc(Long goodsId, String scene);

    void deleteByGoodsId(Long goodsId);
}
