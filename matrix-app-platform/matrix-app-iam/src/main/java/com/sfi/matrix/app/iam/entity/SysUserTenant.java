package com.sfi.matrix.app.iam.entity;

import com.sfi.matrix.boot.data.jpa.entity.LogicDeleteEntity;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * 用户-租户归属（一人多租户的核心关联）。
 *
 * <p>一个账号可挂多个租户，deptId 放这里而非 sys_user，以支持同一账号在不同租户下属于不同部门。</p>
 *
 * @author lianghang
 */
@Entity
@Table(name = "sys_user_tenant")
public class SysUserTenant extends LogicDeleteEntity {

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "tenant_id")
    private String tenantId;

    /** 该账号在此租户下的部门 ID（对应 sys_dept.id） */
    @Column(name = "dept_id")
    private Long deptId;

    /** 在此租户下是否启用：1启用 0停用 */
    @Column(name = "status")
    private Integer status = 1;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    public Long getDeptId() {
        return deptId;
    }

    public void setDeptId(Long deptId) {
        this.deptId = deptId;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

}
