package com.sfi.matrix.app.iam.repository;

import com.sfi.matrix.app.iam.entity.SysOperateLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

/** 操作审计日志 Repository（租户过滤由 @Filter 自动完成）。 */
@Repository
public interface SysOperateLogRepository extends JpaRepository<SysOperateLog, Long>, JpaSpecificationExecutor<SysOperateLog> {
}
