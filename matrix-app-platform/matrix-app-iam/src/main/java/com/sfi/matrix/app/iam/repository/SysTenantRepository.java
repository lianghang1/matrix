package com.sfi.matrix.app.iam.repository;

import com.sfi.matrix.app.iam.entity.SysTenant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 租户 Repository。
 *
 * @author lianghang
 */
@Repository
public interface SysTenantRepository extends JpaRepository<SysTenant, Long>, JpaSpecificationExecutor<SysTenant> {

    Optional<SysTenant> findByTenantCodeAndDeletedFalse(String tenantCode);

    List<SysTenant> findByIdInAndDeletedFalse(List<Long> tenantIds);
}
