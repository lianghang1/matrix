package com.sfi.matrix.app.goods.entity;

import com.sfi.matrix.boot.data.jpa.entity.TenantEntity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.Version;
import java.math.BigDecimal;

/**
 * 库存预占单：记录一张订单在一个 SKU 上当前锁定的数量。
 *
 * <p>一个订单一个 SKU 只有一条记录，数量用「设定目标值」方式修改：
 * 目标值与当前值的差额为正时补锁、为负时释放、相等时幂等不变。</p>
 *
 * <p>状态流转：PENDING 可改数量、可核销、可取消；CONFIRMED 为已核销、可退款；
 * CANCELLED 为已取消；REFUNDED 为已退款。核销、取消、退款只在各自前置状态下生效，
 * 重复调用命中终态时幂等返回，乱序调用报错。</p>
 *
 * <p>rev 为乐观锁版本号，数量每次变更自增，防止并发改数量时差额被重复计算。</p>
 *
 * @author lianghang
 */
@Entity
@Table(name = "go_stock_reservation")
public class StockReservation extends TenantEntity {

    /** 订单号 */
    @Column(name = "order_no")
    private String orderNo;

    /** SKU ID */
    @Column(name = "sku_id")
    private Long skuId;

    /** 仓库ID */
    @Column(name = "warehouse_id")
    private Long warehouseId;

    /** 当前锁定数量 */
    @Column(name = "quantity")
    private BigDecimal quantity;

    /** 修订号：数量变更时自增，乐观并发控制 */
    @Version
    @Column(name = "rev")
    private Integer rev;

    /** 状态：PENDING/CONFIRMED/CANCELLED/REFUNDED */
    @Column(name = "status")
    private String status;

    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }

    public Long getSkuId() { return skuId; }
    public void setSkuId(Long skuId) { this.skuId = skuId; }

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }

    public Integer getRev() { return rev; }
    public void setRev(Integer rev) { this.rev = rev; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
