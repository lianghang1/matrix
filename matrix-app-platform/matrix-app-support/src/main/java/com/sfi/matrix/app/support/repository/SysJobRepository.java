package com.sfi.matrix.app.support.repository;

import com.sfi.matrix.app.support.entity.SysJob;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 任务配置 Repository。
 *
 * @author lianghang
 */
@Repository
public interface SysJobRepository extends JpaRepository<SysJob, Long>, JpaSpecificationExecutor<SysJob> {

    Optional<SysJob> findByJobKeyAndDeletedFalse(String jobKey);

    List<SysJob> findAllByDeletedFalse();
}
