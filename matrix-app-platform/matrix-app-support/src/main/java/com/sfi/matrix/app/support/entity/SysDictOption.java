package com.sfi.matrix.app.support.entity;

import com.sfi.matrix.boot.data.jpa.entity.TenantLogicDeleteEntity;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * 字典选项（子表）。
 *
 * <p>通过 dictId 关联 {@link SysDict}；同一字典下 optionCode 唯一定位一个选项，
 * 平台兜底按 optionCode 合并租户与平台两份。</p>
 *
 * @author lianghang
 */
@Entity
@Table(name = "sys_dict_option")
public class SysDictOption extends TenantLogicDeleteEntity {

    /** 所属字典ID，对应 sys_dict.id */
    @Column(name = "dict_id")
    private Long dictId;

    /** 选项编码 */
    @Column(name = "option_code")
    private String optionCode;

    /** 选项显示名 */
    @Column(name = "option_label")
    private String optionLabel;

    @Column(name = "sort_no")
    private Integer sortNo;

    /** 状态：1启用 0停用 */
    @Column(name = "status")
    private Integer status = 1;

    public Long getDictId() {
        return dictId;
    }

    public void setDictId(Long dictId) {
        this.dictId = dictId;
    }

    public String getOptionCode() {
        return optionCode;
    }

    public void setOptionCode(String optionCode) {
        this.optionCode = optionCode;
    }

    public String getOptionLabel() {
        return optionLabel;
    }

    public void setOptionLabel(String optionLabel) {
        this.optionLabel = optionLabel;
    }

    public Integer getSortNo() {
        return sortNo;
    }

    public void setSortNo(Integer sortNo) {
        this.sortNo = sortNo;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

}
