package com.sfi.matrix.app.iam.repository;

import com.sfi.matrix.app.iam.entity.SysUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 用户 Repository。
 *
 * @author lianghang
 */
@Repository
public interface SysUserRepository extends JpaRepository<SysUser, Long>, JpaSpecificationExecutor<SysUser> {

    Optional<SysUser> findByUsernameAndDeletedFalse(String username);

    /** 按 ID 批量查（公告接收人解析：过滤启用/未删除用户） */
    List<SysUser> findByIdInAndDeletedFalse(List<Long> ids);
}
