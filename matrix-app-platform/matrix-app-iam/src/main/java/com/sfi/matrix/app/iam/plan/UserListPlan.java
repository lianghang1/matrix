package com.sfi.matrix.app.iam.plan;

import cn.zhxu.bs.bean.DbField;
import cn.zhxu.bs.bean.SearchBean;

/**
 * 用户列表检索 VO：当前租户下用户的多表视图。
 *
 * @author lianghang
 */
@SearchBean(tables = "sys_user u "
        + "inner join sys_user_tenant ut on ut.user_id = u.id and ut.deleted = false "
        + "left join sys_user_profile p on p.user_id = u.id and p.deleted = false "
        + "left join sys_dept d on d.id = ut.dept_id and d.deleted = false "
        + "left join sys_tenant t on t.id = ut.tenant_id and t.deleted = false")
public class UserListPlan {

    @DbField("u.id")
    private Long id;

    @DbField("u.username")
    private String username;

    @DbField("p.nickname")
    private String nickname;

    @DbField("u.mobile")
    private String mobile;

    @DbField("u.email")
    private String email;

    @DbField("u.account_type")
    private String accountType;

    @DbField("u.status")
    private Integer status;

    @DbField("u.max_sessions")
    private Integer maxSessions;

    @DbField("ut.tenant_id")
    private String tenantId;

    @DbField("t.tenant_name")
    private String tenantName;

    @DbField("ut.dept_id")
    private Long deptId;

    @DbField("d.dept_name")
    private String deptName;

    @DbField("(select group_concat(r.role_name separator ',') from sys_user_role ur "
            + "join sys_role r on r.id = ur.role_id "
            + "where ur.user_id = u.id and ur.tenant_id = ut.tenant_id and ur.deleted = false and r.deleted = false)")
    private String roleNames;

    @DbField("(select concat(',', group_concat(ur.role_id separator ','), ',') from sys_user_role ur "
            + "where ur.user_id = u.id and ur.tenant_id = ut.tenant_id and ur.deleted = false)")
    private String roleIds;

    @DbField("u.create_time")
    private java.time.LocalDateTime createTime;

    @DbField("(select max(l.login_time) from sys_login_log l where l.user_id = u.id and l.success = true)")
    private java.time.LocalDateTime lastLoginTime;

    @DbField("u.deleted")
    private Boolean deleted;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getMobile() { return mobile; }
    public void setMobile(String mobile) { this.mobile = mobile; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getAccountType() { return accountType; }
    public void setAccountType(String accountType) { this.accountType = accountType; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public Integer getMaxSessions() { return maxSessions; }
    public void setMaxSessions(Integer maxSessions) { this.maxSessions = maxSessions; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getTenantName() { return tenantName; }
    public void setTenantName(String tenantName) { this.tenantName = tenantName; }
    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }
    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }
    public String getRoleNames() { return roleNames; }
    public void setRoleNames(String roleNames) { this.roleNames = roleNames; }
    public String getRoleIds() { return roleIds; }
    public void setRoleIds(String roleIds) { this.roleIds = roleIds; }
    public java.time.LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(java.time.LocalDateTime createTime) { this.createTime = createTime; }
    public java.time.LocalDateTime getLastLoginTime() { return lastLoginTime; }
    public void setLastLoginTime(java.time.LocalDateTime lastLoginTime) { this.lastLoginTime = lastLoginTime; }
    public Boolean getDeleted() { return deleted; }
    public void setDeleted(Boolean deleted) { this.deleted = deleted; }
}
