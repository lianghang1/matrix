package com.sfi.matrix.app.support.dto;

/**
 * 字段级变更明细：变更前 / 变更后。
 *
 * @author lianghang
 */
public class FieldChangeVO {

    /** 字段名 */
    private String field;
    /** 变更前值（INSERT 为 null） */
    private String oldValue;
    /** 变更后值（DELETE 为 null） */
    private String newValue;

    public FieldChangeVO() {
    }

    public FieldChangeVO(String field, String oldValue, String newValue) {
        this.field = field;
        this.oldValue = oldValue;
        this.newValue = newValue;
    }

    public String getField() {
        return field;
    }

    public void setField(String field) {
        this.field = field;
    }

    public String getOldValue() {
        return oldValue;
    }

    public void setOldValue(String oldValue) {
        this.oldValue = oldValue;
    }

    public String getNewValue() {
        return newValue;
    }

    public void setNewValue(String newValue) {
        this.newValue = newValue;
    }
}
