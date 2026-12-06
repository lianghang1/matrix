package com.sfi.matrix.app.iam.plan;

import cn.zhxu.bs.bean.DbField;
import cn.zhxu.bs.bean.SearchBean;

/**
 * 角色列表检索 VO：角色主表 + 租户名 + 用户数/菜单数聚合。
 *
 * @author lianghang
 */
@SearchBean(tables = "sys_role r "
        + "left join sys_tenant t on t.id = r.tenant_id and t.deleted = false")
public class RoleListPlan {

    @DbField("r.id")
    private Long id;

    @DbField("r.role_code")
    private String roleCode;

    @DbField("r.role_name")
    private String roleName;

    @DbField("r.role_type")
    private String roleType;

    @DbField("r.built_in")
    private Boolean builtIn;

    @DbField("r.data_scope")
    private String dataScope;

    @DbField("r.data_scope_dept_ids")
    private String dataScopeDeptIds;

    @DbField("r.sort_no")
    private Integer sortNo;

    @DbField("r.status")
    private Integer status;

    @DbField("r.remark")
    private String remark;

    @DbField("r.tenant_id")
    private String tenantId;

    @DbField("t.tenant_name")
    private String tenantName;

    @DbField("r.create_time")
    private java.time.LocalDateTime createTime;

    @DbField("(select count(*) from sys_user_role ur where ur.role_id = r.id and ur.deleted = false)")
    private Long userCount;

    @DbField("(select count(*) from sys_role_menu rm where rm.role_id = r.id and rm.deleted = false)")
    private Long menuCount;

    @DbField("r.deleted")
    private Boolean deleted;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRoleCode() { return roleCode; }
    public void setRoleCode(String roleCode) { this.roleCode = roleCode; }
    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }
    public String getRoleType() { return roleType; }
    public void setRoleType(String roleType) { this.roleType = roleType; }
    public Boolean getBuiltIn() { return builtIn; }
    public void setBuiltIn(Boolean builtIn) { this.builtIn = builtIn; }
    public String getDataScope() { return dataScope; }
    public void setDataScope(String dataScope) { this.dataScope = dataScope; }
    public String getDataScopeDeptIds() { return dataScopeDeptIds; }
    public void setDataScopeDeptIds(String dataScopeDeptIds) { this.dataScopeDeptIds = dataScopeDeptIds; }
    public Integer getSortNo() { return sortNo; }
    public void setSortNo(Integer sortNo) { this.sortNo = sortNo; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getTenantName() { return tenantName; }
    public void setTenantName(String tenantName) { this.tenantName = tenantName; }
    public java.time.LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(java.time.LocalDateTime createTime) { this.createTime = createTime; }
    public Long getUserCount() { return userCount; }
    public void setUserCount(Long userCount) { this.userCount = userCount; }
    public Long getMenuCount() { return menuCount; }
    public void setMenuCount(Long menuCount) { this.menuCount = menuCount; }
    public Boolean getDeleted() { return deleted; }
    public void setDeleted(Boolean deleted) { this.deleted = deleted; }
}
