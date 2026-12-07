package com.sfi.matrix.app.iam.entity;

import com.sfi.matrix.boot.data.jpa.entity.TenantLogicDeleteEntity;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * 角色-菜单（权限）关联（IAM 通用能力）。
 *
 * @author lianghang
 */
@Entity
@Table(name = "sys_role_menu")
public class SysRoleMenu extends TenantLogicDeleteEntity {

    @Column(name = "role_id")
    private Long roleId;

    @Column(name = "menu_id")
    private Long menuId;

    public Long getRoleId() {
        return roleId;
    }

    public void setRoleId(Long roleId) {
        this.roleId = roleId;
    }

    public Long getMenuId() {
        return menuId;
    }

    public void setMenuId(Long menuId) {
        this.menuId = menuId;
    }

}
