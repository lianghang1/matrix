package com.sfi.matrix.app.goods.repository;

import com.sfi.matrix.app.goods.entity.Sku;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * SKU Repository。
 *
 * @author lianghang
 */
@Repository
public interface SkuRepository extends JpaRepository<Sku, Long>, JpaSpecificationExecutor<Sku> {

    List<Sku> findByGoodsId(Long goodsId);

    Optional<Sku> findBySkuCode(String skuCode);

    void deleteByGoodsId(Long goodsId);
}
