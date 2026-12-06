package com.sfi.matrix.app.support.repository;

import com.sfi.matrix.app.support.entity.SysChangeLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

/**
 * 数据变更痕迹仓储：列表/分页走 BS 检索通路，此处仅提供异步落库 save。
 *
 * @author lianghang
 */
@Repository
public interface SysChangeLogRepository extends JpaRepository<SysChangeLog, Long>, JpaSpecificationExecutor<SysChangeLog> {
}
