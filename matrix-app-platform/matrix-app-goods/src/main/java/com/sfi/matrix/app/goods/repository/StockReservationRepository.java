package com.sfi.matrix.app.goods.repository;

import com.sfi.matrix.app.goods.entity.StockReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * 库存预占单仓储。数量与状态变更均带条件更新：
 * 数量变更带 rev 乐观锁，状态迁移带前置状态，并发下重复操作由影响行数守卫。
 *
 * @author lianghang
 */
@Repository
public interface StockReservationRepository extends JpaRepository<StockReservation, Long>, JpaSpecificationExecutor<StockReservation> {

    /** 按订单号 + SKU 查预占单（任意状态），用于状态机判断与幂等。 */
    Optional<StockReservation> findByTenantIdAndOrderNoAndSkuId(
            String tenantId, String orderNo, Long skuId);

    /**
     * 设定锁定数量：带 rev 乐观锁，仅待核销状态生效。
     * 并发改数量时只有一个请求能通过（乐观锁冲突由影响行数反映）。
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update StockReservation r set r.quantity = :target, r.rev = r.rev + 1 "
            + "where r.id = :id and r.tenantId = :tenantId and r.rev = :rev "
            + "and r.status = :status")
    int setQuantity(@Param("id") Long id, @Param("tenantId") String tenantId,
                    @Param("target") BigDecimal target, @Param("rev") Integer rev,
                    @Param("status") String status);

    /** 状态迁移：仅在指定前置状态下生效，重复核销/取消/退款不会再次改变状态。 */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update StockReservation r set r.status = :toStatus, r.rev = r.rev + 1 "
            + "where r.id = :id and r.tenantId = :tenantId and r.status = :fromStatus")
    int changeStatus(@Param("id") Long id, @Param("tenantId") String tenantId,
                     @Param("fromStatus") String fromStatus, @Param("toStatus") String toStatus);
}
