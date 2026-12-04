package com.sfi.matrix.app.support.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 数据变更痕迹视图：实体字段 + 反序列化后的字段级明细。
 *
 * @author lianghang
 */
public class ChangeLogVO {

    private Long id;
    private String businessName;
    private String tableName;
    private String recordId;
    private String operateType;
    /** 字段级变更明细（由 changes JSON 反序列化） */
    private List<FieldChangeVO> changes;
    private String operator;
    private String traceId;
    private LocalDateTime occurredAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getBusinessName() {
        return businessName;
    }

    public void setBusinessName(String businessName) {
        this.businessName = businessName;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getRecordId() {
        return recordId;
    }

    public void setRecordId(String recordId) {
        this.recordId = recordId;
    }

    public String getOperateType() {
        return operateType;
    }

    public void setOperateType(String operateType) {
        this.operateType = operateType;
    }

    public List<FieldChangeVO> getChanges() {
        return changes;
    }

    public void setChanges(List<FieldChangeVO> changes) {
        this.changes = changes;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public String getTraceId() {
        return traceId;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public void setOccurredAt(LocalDateTime occurredAt) {
        this.occurredAt = occurredAt;
    }
}
