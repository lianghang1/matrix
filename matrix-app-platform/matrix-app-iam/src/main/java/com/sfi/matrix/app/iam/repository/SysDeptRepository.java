package com.sfi.matrix.app.iam.repository;

import com.sfi.matrix.app.iam.entity.SysDept;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 部门 Repository。
 *
 * @author lianghang
 */
@Repository
public interface SysDeptRepository extends JpaRepository<SysDept, Long>, JpaSpecificationExecutor<SysDept> {

    /** 按租户查未删除部门（数据权限部门子树构树用）。 */
    List<SysDept> findByTenantIdAndDeletedFalse(String tenantId);
}
