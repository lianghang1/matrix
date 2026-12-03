package com.sfi.matrix.app.iam.service;

import com.sfi.matrix.app.iam.entity.SysUser;
import com.sfi.matrix.app.iam.entity.SysUserRole;
import com.sfi.matrix.app.iam.entity.SysUserTenant;
import com.sfi.matrix.app.iam.repository.SysUserRepository;
import com.sfi.matrix.app.iam.repository.SysUserRoleRepository;
import com.sfi.matrix.app.iam.repository.SysUserTenantRepository;
import com.sfi.matrix.boot.core.contract.NoticeRecipientProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 公告接收人解析实现：由 iam 提供（持有用户/角色/部门关系表），注册为 Bean 供 support 调用。
 *
 * <p>范围展开统一收口到这里：ALL 取该租户全部归属，ROLE 经 sys_user_role，DEPT 经
 * sys_user_tenant.dept_id；最终都批量查 sys_user 过滤启用（status=1）、未删除，转 accountId
 * 字符串（= sys_user.id，与审计人口径一致）。SPECIFIED 由调用方直接透传，不走本实现。</p>
 *
 * @author lianghang
 */
@Component
public class NoticeRecipientProviderImpl implements NoticeRecipientProvider {

    private final SysUserRepository userRepository;
    private final SysUserRoleRepository userRoleRepository;
    private final SysUserTenantRepository userTenantRepository;

    public NoticeRecipientProviderImpl(SysUserRepository userRepository,
                                       SysUserRoleRepository userRoleRepository,
                                       SysUserTenantRepository userTenantRepository) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.userTenantRepository = userTenantRepository;
    }

    @Override
    public List<String> resolveRecipients(String scopeType, List<String> scopeValue, String tenantId) {
        if (tenantId == null || tenantId.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> userIds = new LinkedHashSet<>();
        try {
            if ("ALL".equalsIgnoreCase(scopeType)) {
                for (SysUserTenant ut : userTenantRepository.findByTenantIdAndDeletedFalse(tenantId)) {
                    if (ut.getUserId() != null && (ut.getStatus() == null || ut.getStatus() == 1)) {
                        userIds.add(ut.getUserId());
                    }
                }
            } else if ("ROLE".equalsIgnoreCase(scopeType) && scopeValue != null && !scopeValue.isEmpty()) {
                List<Long> roleIds = toLongList(scopeValue);
                if (!roleIds.isEmpty()) {
                    for (SysUserRole ur : userRoleRepository
                            .findByTenantIdAndRoleIdInAndDeletedFalse(tenantId, roleIds)) {
                        if (ur.getUserId() != null) {
                            userIds.add(ur.getUserId());
                        }
                    }
                    // 角色范围内也要排除该租户下已停用/未归属的用户
                    retainActiveInTenant(userIds, tenantId);
                }
            } else if ("DEPT".equalsIgnoreCase(scopeType) && scopeValue != null && !scopeValue.isEmpty()) {
                List<Long> deptIds = toLongList(scopeValue);
                if (!deptIds.isEmpty()) {
                    for (SysUserTenant ut : userTenantRepository
                            .findByTenantIdAndDeptIdInAndDeletedFalse(tenantId, deptIds)) {
                        if (ut.getUserId() != null && (ut.getStatus() == null || ut.getStatus() == 1)) {
                            userIds.add(ut.getUserId());
                        }
                    }
                }
            }
        } catch (Exception e) {
            // 解析失败返回空，由上层提示"未解析到接收人"，不抛异常打断发布
            return Collections.emptyList();
        }
        if (userIds.isEmpty()) {
            return Collections.emptyList();
        }
        // 批量过滤启用用户（status=1）
        List<SysUser> users = userRepository.findByIdInAndDeletedFalse(new ArrayList<>(userIds));
        return users.stream()
                .filter(u -> u.getStatus() == null || u.getStatus() == 1)
                .map(u -> String.valueOf(u.getId()))
                .collect(Collectors.toList());
    }

    /** ROLE 范围：仅保留在该租户下归属且启用的用户 */
    private void retainActiveInTenant(Set<Long> userIds, String tenantId) {
        if (userIds.isEmpty()) {
            return;
        }
        List<SysUserTenant> tenants = userTenantRepository.findByTenantIdAndDeletedFalse(tenantId);
        Set<Long> active = tenants.stream()
                .filter(ut -> ut.getUserId() != null && (ut.getStatus() == null || ut.getStatus() == 1))
                .map(SysUserTenant::getUserId)
                .collect(Collectors.toSet());
        userIds.retainAll(active);
    }

    private List<Long> toLongList(List<String> values) {
        List<Long> result = new ArrayList<>();
        for (String v : values) {
            try {
                result.add(Long.valueOf(v.trim()));
            } catch (NumberFormatException ignored) {
                // 忽略非法 ID
            }
        }
        return result;
    }
}
