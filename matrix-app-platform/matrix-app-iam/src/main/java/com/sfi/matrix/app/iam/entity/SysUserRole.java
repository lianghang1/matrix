package com.sfi.matrix.app.iam.entity;

import com.sfi.matrix.boot.data.jpa.entity.TenantLogicDeleteEntity;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * 用户-角色关联（IAM 通用能力）。
 *
 * @author lianghang
 */
@Entity
@Table(name = "sys_user_role")
public class SysUserRole extends TenantLogicDeleteEntity {

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "role_id")
    private Long roleId;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getRoleId() {
        return roleId;
    }

    public void setRoleId(Long roleId) {
        this.roleId = roleId;
    }

}
