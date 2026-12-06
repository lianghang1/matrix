package com.sfi.matrix.app.iam.repository;

import com.sfi.matrix.app.iam.entity.SysUserProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 用户资料 Repository（1:1）。
 *
 * @author lianghang
 */
@Repository
public interface SysUserProfileRepository extends JpaRepository<SysUserProfile, Long>, JpaSpecificationExecutor<SysUserProfile> {

    Optional<SysUserProfile> findByUserIdAndDeletedFalse(Long userId);
}
