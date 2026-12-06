package com.sfi.matrix.app.support.service;

import cn.zhxu.bs.util.MapBuilder;
import com.fasterxml.jackson.core.type.TypeReference;
import com.sfi.matrix.app.support.dto.ChangeLogVO;
import com.sfi.matrix.app.support.dto.FieldChangeVO;
import com.sfi.matrix.app.support.entity.SysChangeLog;
import com.sfi.matrix.app.support.repository.SysChangeLogRepository;
import com.sfi.matrix.boot.core.result.PageResult;
import com.sfi.matrix.boot.core.util.JsonUtils;
import com.sfi.matrix.boot.data.search.query.SearchExecutor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 数据变更痕迹查询：分页与列表走 BS 通路，实体 → VO 时反序列化字段级明细。
 *
 * @author lianghang
 */
@Service
public class ChangeLogService {

    private final SysChangeLogRepository repository;
    private final SearchExecutor searchExecutor;

    public ChangeLogService(SysChangeLogRepository repository, SearchExecutor searchExecutor) {
        this.repository = repository;
        this.searchExecutor = searchExecutor;
    }

    /** 单条详情：查不到返回 null（Controller 侧转 404 语义）。 */
    public ChangeLogVO get(Long id) {
        if (id == null) {
            return null;
        }
        return repository.findById(id).map(this::toVO).orElse(null);
    }

    /** 某条记录的全量痕迹，按发生时间+自增 id 升序（快照回溯用，id 兜同毫秒排序）。 */
    public List<ChangeLogVO> history(MapBuilder params) {
        params.orderBy("occurredAt", "asc").orderBy("id", "asc");
        return searchExecutor.listAll(SysChangeLog.class, params)
                .stream().map(this::toVO).collect(Collectors.toList());
    }

    /** 实体分页 → VO 分页（保留分页元数据，逐条转换明细）。 */
    public PageResult<ChangeLogVO> toVoPage(PageResult<SysChangeLog> page) {
        List<ChangeLogVO> vos = page.getList().stream().map(this::toVO).collect(Collectors.toList());
        return PageResult.of(vos, page.getTotal(), page.getPageNo(), page.getPageSize());
    }

    private ChangeLogVO toVO(SysChangeLog entity) {
        ChangeLogVO vo = new ChangeLogVO();
        vo.setId(entity.getId());
        vo.setBusinessName(entity.getBusinessName());
        vo.setTableName(entity.getTableName());
        vo.setRecordId(entity.getRecordId());
        vo.setOperateType(entity.getOperateType());
        vo.setChanges(parseChanges(entity.getChanges()));
        vo.setOperator(entity.getOperator());
        vo.setTraceId(entity.getTraceId());
        vo.setOccurredAt(entity.getOccurredAt());
        return vo;
    }

    /** changes JSON → List<FieldChangeVO>；空/异常返回空列表，不让脏数据打断查询。 */
    private List<FieldChangeVO> parseChanges(String json) {
        if (json == null || json.isEmpty()) {
            return Collections.emptyList();
        }
        try {
            List<FieldChangeVO> list = JsonUtils.fromJson(json, new TypeReference<List<FieldChangeVO>>() {});
            return list == null ? Collections.emptyList() : list;
        } catch (RuntimeException e) {
            return Collections.emptyList();
        }
    }
}
