package com.sfi.matrix.app.goods.repository;

import com.sfi.matrix.app.goods.entity.Stock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import javax.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * 库存台账 Repository。
 *
 * <p>条件更新用 JPQL 原子 UPDATE：@Modifying 不经 Hibernate @Filter，
 * 故每条语句显式带 tenant_id 与 deleted 条件；where 条件即不变量守卫，
 * 影响行数为 0 表示条件不满足（库存/锁定不足），由 Service 抛业务异常。</p>
 *
 * @author lianghang
 */
@Repository
public interface StockRepository extends JpaRepository<Stock, Long>, JpaSpecificationExecutor<Stock> {

    Optional<Stock> findBySkuIdAndWarehouseId(Long skuId, Long warehouseId);

    /**
     * 悲观写锁读取台账：同一 SKU × 仓库 的库存动作在此行上串行。
     * 所有改库存的入口先取这把锁，再执行条件更新，杜绝并发下的差额重复计算与超卖。
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Stock s where s.id = :id and s.tenantId = :tenantId and s.deleted = false")
    Optional<Stock> findForUpdate(@Param("id") Long id, @Param("tenantId") String tenantId);

    List<Stock> findBySkuId(Long skuId);

    /** 入库：在库 +n */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Stock s set s.quantity = s.quantity + :n "
            + "where s.id = :id and s.tenantId = :tenantId and s.deleted = false")
    int inbound(@Param("id") Long id, @Param("tenantId") String tenantId, @Param("n") BigDecimal n);

    /** 锁定：在库不变，locked += n，前提可用量 ≥ n */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Stock s set s.lockedQty = s.lockedQty + :n "
            + "where s.id = :id and s.tenantId = :tenantId and s.deleted = false "
            + "and (s.quantity - s.lockedQty) >= :n")
    int lock(@Param("id") Long id, @Param("tenantId") String tenantId, @Param("n") BigDecimal n);

    /** 解锁：locked -= n，前提 locked ≥ n */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Stock s set s.lockedQty = s.lockedQty - :n "
            + "where s.id = :id and s.tenantId = :tenantId and s.deleted = false "
            + "and s.lockedQty >= :n")
    int unlock(@Param("id") Long id, @Param("tenantId") String tenantId, @Param("n") BigDecimal n);

    /** 结算出库（核销锁定）：quantity -= n 且 locked -= n，前提 locked ≥ n */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Stock s set s.quantity = s.quantity - :n, s.lockedQty = s.lockedQty - :n "
            + "where s.id = :id and s.tenantId = :tenantId and s.deleted = false "
            + "and s.lockedQty >= :n")
    int outboundFromLock(@Param("id") Long id, @Param("tenantId") String tenantId, @Param("n") BigDecimal n);

    /**
     * 撤销核销：quantity += n 且 locked += n，核销的逆操作。
     * 两列同增，可售量与不变量 locked ≤ quantity 均保持不变，无需额外守卫。
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Stock s set s.quantity = s.quantity + :n, s.lockedQty = s.lockedQty + :n "
            + "where s.id = :id and s.tenantId = :tenantId and s.deleted = false")
    int restoreToLock(@Param("id") Long id, @Param("tenantId") String tenantId, @Param("n") BigDecimal n);

    /** 手动发货（无锁定）：quantity -= n，前提可用量 ≥ n */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Stock s set s.quantity = s.quantity - :n "
            + "where s.id = :id and s.tenantId = :tenantId and s.deleted = false "
            + "and (s.quantity - s.lockedQty) >= :n")
    int outboundDirect(@Param("id") Long id, @Param("tenantId") String tenantId, @Param("n") BigDecimal n);

    /** 退货还原：quantity += n，locked 不变 */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Stock s set s.quantity = s.quantity + :n "
            + "where s.id = :id and s.tenantId = :tenantId and s.deleted = false")
    int restore(@Param("id") Long id, @Param("tenantId") String tenantId, @Param("n") BigDecimal n);

    /** 损益：quantity += delta（delta 可正可负），负向需可用量 ≥ |delta| */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Stock s set s.quantity = s.quantity + :delta "
            + "where s.id = :id and s.tenantId = :tenantId and s.deleted = false "
            + "and (:delta >= 0 or (s.quantity - s.lockedQty) >= -:delta)")
    int adjust(@Param("id") Long id, @Param("tenantId") String tenantId, @Param("delta") BigDecimal delta);
}
