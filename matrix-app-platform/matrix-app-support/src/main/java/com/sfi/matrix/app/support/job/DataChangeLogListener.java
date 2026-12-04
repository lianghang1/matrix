package com.sfi.matrix.app.support.job;

import com.sfi.matrix.app.support.dto.FieldChangeVO;
import com.sfi.matrix.app.support.entity.SysChangeLog;
import com.sfi.matrix.app.support.repository.SysChangeLogRepository;
import com.sfi.matrix.boot.core.util.JsonUtils;
import com.sfi.matrix.boot.data.jpa.datachange.DataChangedEvent;
import com.sfi.matrix.boot.data.jpa.datasource.DataSourceContextHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 数据变更痕迹落库消费者：{@code @DataChange} 实体的 POST_COMMIT 事件 → 痕迹表。
 *
 * <p>框架在事务提交后发布 {@link DataChangedEvent}，本消费者经专用池异步落库。
 * 事件对象在请求线程已取齐全部字段（含 operator/traceId/occurredAt），异步线程无需还原上下文。</p>
 *
 * <p>两个关键防御：
 * <ol>
 *   <li>入口清空数据源上下文——TTL 会把业务方法的数据源 key 带进异步线程，
 *       不清会写到业务从库（已由多数据源组合测试实测）；清空后路由器回落主库。</li>
 *   <li>全程吞异常——痕迹是旁路审计，落库失败绝不能影响业务主流程。</li>
 * </ol>
 *
 * @author lianghang
 */
@Component
public class DataChangeLogListener {

    private static final Logger log = LoggerFactory.getLogger(DataChangeLogListener.class);

    private final SysChangeLogRepository repository;

    public DataChangeLogListener(SysChangeLogRepository repository) {
        this.repository = repository;
    }

    @Async("changeLogExecutor")
    @EventListener
    public void onDataChanged(DataChangedEvent event) {
        try {
            clearDataSourceContext();
            repository.save(toEntity(event));
        } catch (Exception e) {
            log.warn("[change-log] 数据变更痕迹落库失败，忽略: {}", e.getMessage());
        }
    }

    /** 清空异步线程继承的数据源 key，使路由回落主库（栈空时 peek 返回 null，循环安全）。 */
    private void clearDataSourceContext() {
        while (DataSourceContextHolder.peek() != null) {
            DataSourceContextHolder.pop();
        }
    }

    private SysChangeLog toEntity(DataChangedEvent event) {
        SysChangeLog entity = new SysChangeLog();
        entity.setBusinessName(event.getBusinessName());
        entity.setTableName(event.getTableName());
        entity.setRecordId(event.getRecordId());
        entity.setOperateType(event.getOperateType() == null ? null : event.getOperateType().name());
        entity.setChanges(toChangesJson(event.getChanges()));
        entity.setOperator(event.getOperator());
        entity.setTraceId(event.getTraceId());
        entity.setOccurredAt(event.getOccurredAt() == null ? LocalDateTime.now() : event.getOccurredAt());
        // 审计字段手动补：异步线程无登录上下文；operator 已在事件里取齐
        entity.setCreateTime(entity.getOccurredAt());
        entity.setCreateBy(event.getOperator());
        return entity;
    }

    /** FieldChange（框架 POJO，仅 getter）→ 有 setter 的 VO 再序列化，保证查询侧可反序列化。 */
    private String toChangesJson(List<DataChangedEvent.FieldChange> changes) {
        if (changes == null || changes.isEmpty()) {
            return null;
        }
        List<FieldChangeVO> vos = changes.stream()
                .map(c -> new FieldChangeVO(c.getField(), c.getOldValue(), c.getNewValue()))
                .collect(Collectors.toList());
        return JsonUtils.toJson(vos);
    }
}
