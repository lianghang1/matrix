package com.sfi.matrix.app.goods.entity;

import com.sfi.matrix.boot.data.jpa.entity.TenantLogicDeleteEntity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * 库存流水：每次库存变动只增一条，记动作、变动量、前后快照与业务单号。
 * 幂等键 idemKey 唯一，防止重复结算/退款重复加减库存。
 *
 * @author lianghang
 */
@Entity
@Table(name = "go_stock_flow")
public class StockFlow extends TenantLogicDeleteEntity {

    /** SKU ID */
    @Column(name = "sku_id")
    private Long skuId;

    /** 仓库ID */
    @Column(name = "warehouse_id")
    private Long warehouseId;

    /** 业务域：ORDER订单 / INV进销存 */
    @Column(name = "biz_domain")
    private String bizDomain;

    /** 动作：IN/OUT/LOCK/UNLOCK/CANCEL/CONFIRM/REFUND/TRANSFER_OUT/TRANSFER_IN/CHECK */
    @Column(name = "action")
    private String action;

    /** 变动量（正为增加在库、负为减少；锁定/解锁记 locked 的变化量） */
    @Column(name = "change_qty")
    private java.math.BigDecimal changeQty;

    /** 变动后在库量快照 */
    @Column(name = "after_quantity")
    private java.math.BigDecimal afterQuantity;

    /** 变动后锁定量快照 */
    @Column(name = "after_locked_qty")
    private java.math.BigDecimal afterLockedQty;

    /** 业务单号（追溯用，可重复） */
    @Column(name = "biz_no")
    private String bizNo;

    /** 操作幂等键（唯一，防重复） */
    @Column(name = "idem_key")
    private String idemKey;

    /** 备注 */
    @Column(name = "remark")
    private String remark;

    public Long getSkuId() { return skuId; }
    public void setSkuId(Long skuId) { this.skuId = skuId; }

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public String getBizDomain() { return bizDomain; }
    public void setBizDomain(String bizDomain) { this.bizDomain = bizDomain; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public java.math.BigDecimal getChangeQty() { return changeQty; }
    public void setChangeQty(java.math.BigDecimal changeQty) { this.changeQty = changeQty; }

    public java.math.BigDecimal getAfterQuantity() { return afterQuantity; }
    public void setAfterQuantity(java.math.BigDecimal afterQuantity) { this.afterQuantity = afterQuantity; }

    public java.math.BigDecimal getAfterLockedQty() { return afterLockedQty; }
    public void setAfterLockedQty(java.math.BigDecimal afterLockedQty) { this.afterLockedQty = afterLockedQty; }

    public String getBizNo() { return bizNo; }
    public void setBizNo(String bizNo) { this.bizNo = bizNo; }

    public String getIdemKey() { return idemKey; }
    public void setIdemKey(String idemKey) { this.idemKey = idemKey; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
