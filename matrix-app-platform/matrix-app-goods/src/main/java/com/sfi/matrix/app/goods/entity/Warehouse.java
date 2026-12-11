package com.sfi.matrix.app.goods.entity;

import com.sfi.matrix.boot.data.jpa.entity.TenantLogicDeleteEntity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * 仓库。
 *
 * @author lianghang
 */
@Entity
@Table(name = "go_warehouse")
public class Warehouse extends TenantLogicDeleteEntity {

    /** 仓库编码，租户内唯一 */
    @Column(name = "warehouse_code")
    private String warehouseCode;

    /** 仓库名称 */
    @Column(name = "warehouse_name")
    private String warehouseName;

    /** 地址 */
    @Column(name = "address")
    private String address;

    /** 状态：1 启用 0 停用 */
    @Column(name = "status")
    private Integer status;

    public String getWarehouseCode() { return warehouseCode; }
    public void setWarehouseCode(String warehouseCode) { this.warehouseCode = warehouseCode; }

    public String getWarehouseName() { return warehouseName; }
    public void setWarehouseName(String warehouseName) { this.warehouseName = warehouseName; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
