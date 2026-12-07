package com.sfi.matrix.app.iam.repository;

import com.sfi.matrix.app.iam.entity.SysOperateLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface SysOperateLogRepository extends JpaRepository<SysOperateLog, Long>, JpaSpecificationExecutor<SysOperateLog> {
}
