package com.sfi.matrix.app.support.repository;

import com.sfi.matrix.app.support.entity.SysConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 系统参数 Repository。
 *
 * @author lianghang
 */
@Repository
public interface SysConfigRepository extends JpaRepository<SysConfig, Long>, JpaSpecificationExecutor<SysConfig> {

    Optional<SysConfig> findByConfigKeyAndDeletedFalse(String configKey);

    Optional<SysConfig> findByTenantIdAndConfigKeyAndDeletedFalse(String tenantId, String configKey);

    Optional<SysConfig> findByTenantIdAndConfigGroupAndConfigKeyAndDeletedFalse(
            String tenantId, String configGroup, String configKey);

    List<SysConfig> findByTenantIdAndConfigGroupAndDeletedFalseOrderByConfigKeyAsc(
            String tenantId, String configGroup);

    /** 按配置分组前缀查询（通知/文件渠道配置枚举用，如 conflux.notify.*） */
    List<SysConfig> findByConfigGroupStartingWithAndDeletedFalse(String configGroupPrefix);
}
