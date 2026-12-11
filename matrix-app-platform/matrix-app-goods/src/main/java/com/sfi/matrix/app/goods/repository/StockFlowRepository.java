package com.sfi.matrix.app.goods.repository;

import com.sfi.matrix.app.goods.entity.StockFlow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 库存流水 Repository。只增不改；idemKey 唯一保证幂等。
 *
 * @author lianghang
 */
@Repository
public interface StockFlowRepository extends JpaRepository<StockFlow, Long>, JpaSpecificationExecutor<StockFlow> {

    Optional<StockFlow> findByIdemKey(String idemKey);

    List<StockFlow> findByBizNoOrderByCreateTimeAsc(String bizNo);

    /** 按业务域 + 单号追溯流水，订单与进销存的流水互不混显。 */
    List<StockFlow> findByBizDomainAndBizNoOrderByCreateTimeAsc(String bizDomain, String bizNo);

    List<StockFlow> findBySkuIdOrderByCreateTimeAsc(Long skuId);

    long countByTenantIdAndBizNoAndSkuId(String tenantId, String bizNo, Long skuId);
}
