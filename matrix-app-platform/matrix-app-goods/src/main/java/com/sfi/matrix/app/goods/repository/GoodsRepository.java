package com.sfi.matrix.app.goods.repository;

import com.sfi.matrix.app.goods.entity.Goods;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 商品/服务 Repository。
 *
 * @author lianghang
 */
@Repository
public interface GoodsRepository extends JpaRepository<Goods, Long>, JpaSpecificationExecutor<Goods> {

    Optional<Goods> findByGoodsCode(String goodsCode);

    List<Goods> findByGoodsType(String goodsType);
}
