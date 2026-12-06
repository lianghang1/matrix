package com.sfi.matrix.app.iam.plan;

import cn.zhxu.bs.bean.DbField;
import cn.zhxu.bs.bean.SearchBean;

/**
 * 套餐列表检索 VO：主表 + 已分配菜单数/已开通租户数聚合。
 *
 * @author lianghang
 */
@SearchBean(tables = "sys_tenant_package p")
public class PackageListPlan {

    @DbField("p.id")
    private Long id;

    @DbField("p.package_code")
    private String packageCode;

    @DbField("p.package_name")
    private String packageName;

    @DbField("p.status")
    private Integer status;

    @DbField("p.remark")
    private String remark;

    @DbField("p.create_time")
    private java.time.LocalDateTime createTime;

    @DbField("(select count(*) from sys_package_menu pm where pm.package_id = p.id and pm.deleted = false)")
    private Long menuCount;

    @DbField("(select count(*) from sys_tenant t where t.package_id = p.id and t.deleted = false)")
    private Long tenantCount;

    @DbField("p.deleted")
    private Boolean deleted;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPackageCode() { return packageCode; }
    public void setPackageCode(String packageCode) { this.packageCode = packageCode; }
    public String getPackageName() { return packageName; }
    public void setPackageName(String packageName) { this.packageName = packageName; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public java.time.LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(java.time.LocalDateTime createTime) { this.createTime = createTime; }
    public Long getMenuCount() { return menuCount; }
    public void setMenuCount(Long menuCount) { this.menuCount = menuCount; }
    public Long getTenantCount() { return tenantCount; }
    public void setTenantCount(Long tenantCount) { this.tenantCount = tenantCount; }
    public Boolean getDeleted() { return deleted; }
    public void setDeleted(Boolean deleted) { this.deleted = deleted; }
}
