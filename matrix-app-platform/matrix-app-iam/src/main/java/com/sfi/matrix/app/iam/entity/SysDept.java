package com.sfi.matrix.app.iam.entity;

import com.sfi.matrix.boot.data.jpa.entity.TenantLogicDeleteEntity;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * 部门（租户内部组织结构，数据权限的软边界）。
 *
 * <p>同一账号在不同租户下可属于不同部门（见 SysUserTenant.deptId）。</p>
 *
 * @author lianghang
 */
@Entity
@Table(name = "sys_dept")
public class SysDept extends TenantLogicDeleteEntity {

    @Column(name = "dept_name")
    private String deptName;

    @Column(name = "parent_id")
    private Long parentId;

    @Column(name = "sort_no")
    private Integer sortNo;

    /** 部门负责人（sys_user.id） */
    @Column(name = "leader_id")
    private Long leaderId;

    @Column(name = "status")
    private Integer status = 1;

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public Integer getSortNo() {
        return sortNo;
    }

    public void setSortNo(Integer sortNo) {
        this.sortNo = sortNo;
    }

    public Long getLeaderId() {
        return leaderId;
    }

    public void setLeaderId(Long leaderId) {
        this.leaderId = leaderId;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

}
