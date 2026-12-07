package com.sfi.matrix.app.iam.entity;

import com.sfi.matrix.boot.data.jpa.entity.LogicDeleteEntity;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * 套餐-菜单关联（套餐能开通哪些菜单，全局表）。
 *
 * @author lianghang
 */
@Entity
@Table(name = "sys_package_menu")
public class SysPackageMenu extends LogicDeleteEntity {

    @Column(name = "package_id")
    private Long packageId;

    @Column(name = "menu_id")
    private Long menuId;

    public Long getPackageId() {
        return packageId;
    }

    public void setPackageId(Long packageId) {
        this.packageId = packageId;
    }

    public Long getMenuId() {
        return menuId;
    }

    public void setMenuId(Long menuId) {
        this.menuId = menuId;
    }

}
