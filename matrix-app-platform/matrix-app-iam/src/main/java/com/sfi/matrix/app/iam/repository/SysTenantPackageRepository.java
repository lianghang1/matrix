package com.sfi.matrix.app.iam.repository;

import com.sfi.matrix.app.iam.entity.SysTenantPackage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 租户套餐 Repository（全局，不参与租户过滤）。
 *
 * @author lianghang
 */
@Repository
public interface SysTenantPackageRepository extends JpaRepository<SysTenantPackage, Long>, JpaSpecificationExecutor<SysTenantPackage> {

    Optional<SysTenantPackage> findByPackageCodeAndDeletedFalse(String packageCode);
}
