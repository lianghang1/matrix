package com.sfi.matrix.app.iam.repository;

import com.sfi.matrix.app.iam.entity.SysAccessLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

/** 统一访问日志 Repository。 */
@Repository
public interface SysAccessLogRepository extends JpaRepository<SysAccessLog, Long>, JpaSpecificationExecutor<SysAccessLog> {
}
