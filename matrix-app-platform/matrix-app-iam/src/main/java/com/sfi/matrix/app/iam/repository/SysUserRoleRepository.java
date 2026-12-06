package com.sfi.matrix.app.iam.repository;

import com.sfi.matrix.app.iam.entity.SysUserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 用户-角色关联 Repository。
 *
 * @author lianghang
 */
@Repository
public interface SysUserRoleRepository extends JpaRepository<SysUserRole, Long>, JpaSpecificationExecutor<SysUserRole> {

    List<SysUserRole> findByUserIdAndDeletedFalse(Long userId);

    /** 按租户 + 角色批量查用户（公告按角色范围展开用） */
    List<SysUserRole> findByTenantIdAndRoleIdInAndDeletedFalse(String tenantId, List<Long> roleIds);

    /** 按用户+租户查角色关联（登录/切租户无态阶段显式隔离） */
    List<SysUserRole> findByUserIdAndTenantIdAndDeletedFalse(Long userId, String tenantId);

    void deleteByUserId(Long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from SysUserRole r where r.userId = :userId and r.tenantId = :tenantId")
    void deleteByUserIdAndTenantId(@Param("userId") Long userId, @Param("tenantId") String tenantId);
}
