package com.sfi.matrix.app.support.repository;

import com.sfi.matrix.app.support.entity.SysMessageTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 消息模板 Repository。
 *
 * @author lianghang
 */
@Repository
public interface SysMessageTemplateRepository extends JpaRepository<SysMessageTemplate, Long>, JpaSpecificationExecutor<SysMessageTemplate> {

    Optional<SysMessageTemplate> findByTenantIdAndTemplateCodeAndDeletedFalse(String tenantId, String templateCode);

    Optional<SysMessageTemplate> findByTemplateCodeAndDeletedFalse(String templateCode);
}
