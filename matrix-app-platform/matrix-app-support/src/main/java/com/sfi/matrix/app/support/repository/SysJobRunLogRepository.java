package com.sfi.matrix.app.support.repository;

import com.sfi.matrix.app.support.entity.SysJobRunLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

/**
 * 任务执行日志 Repository。
 *
 * @author lianghang
 */
@Repository
public interface SysJobRunLogRepository extends JpaRepository<SysJobRunLog, Long>, JpaSpecificationExecutor<SysJobRunLog> {

    Page<SysJobRunLog> findByJobKeyOrderByIdDesc(String jobKey, Pageable pageable);
}
