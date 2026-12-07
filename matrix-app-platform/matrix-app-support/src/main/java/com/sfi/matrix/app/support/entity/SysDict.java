package com.sfi.matrix.app.support.entity;

import com.sfi.matrix.boot.data.jpa.entity.TenantLogicDeleteEntity;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * 字典（主表）。
 *
 * <p>描述"有哪些字典"，如 sys_normal_disable（系统正常/停用）。
 * 具体选项在 {@link SysDictOption} 中按 dictId 关联。</p>
 *
 * @author lianghang
 */
@Entity
@Table(name = "sys_dict")
public class SysDict extends TenantLogicDeleteEntity {

    /** 字典编码 */
    @Column(name = "dict_code")
    private String dictCode;

    /** 字典名称 */
    @Column(name = "dict_name")
    private String dictName;

    @Column(name = "remark")
    private String remark;

    /** 状态：1启用 0停用 */
    @Column(name = "status")
    private Integer status = 1;

    public String getDictCode() {
        return dictCode;
    }

    public void setDictCode(String dictCode) {
        this.dictCode = dictCode;
    }

    public String getDictName() {
        return dictName;
    }

    public void setDictName(String dictName) {
        this.dictName = dictName;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

}
