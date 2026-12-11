package com.sfi.matrix.app.goods.entity;

import com.sfi.matrix.boot.data.jpa.entity.TenantLogicDeleteEntity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * 库存台账：SKU × 仓库 唯一一条。
 * quantity 在库实物总量（含被锁定的），lockedQty 被订单预占量；
 * 可售量 = quantity − lockedQty，为计算字段不落库。
 * 不变量：0 ≤ lockedQty ≤ quantity。
 *
 * @author lianghang
 */
@Entity
@Table(name = "go_stock")
public class Stock extends TenantLogicDeleteEntity {

    /** SKU ID */
    @Column(name = "sku_id")
    private Long skuId;

    /** 仓库ID */
    @Column(name = "warehouse_id")
    private Long warehouseId;

    /** 在库总量（含锁定） */
    @Column(name = "quantity")
    private java.math.BigDecimal quantity;

    /** 已锁定量（被订单预占） */
    @Column(name = "locked_qty")
    private java.math.BigDecimal lockedQty;

    public Long getSkuId() { return skuId; }
    public void setSkuId(Long skuId) { this.skuId = skuId; }

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public java.math.BigDecimal getQuantity() { return quantity; }
    public void setQuantity(java.math.BigDecimal quantity) { this.quantity = quantity; }

    public java.math.BigDecimal getLockedQty() { return lockedQty; }
    public void setLockedQty(java.math.BigDecimal lockedQty) { this.lockedQty = lockedQty; }
}
