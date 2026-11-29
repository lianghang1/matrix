package com.sfi.matrix.app.iam.config;

import com.sfi.matrix.boot.starter.security.config.SecurityProperties;
import com.sfi.matrix.boot.starter.security.policy.PasswordPolicyValidator;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * IAM 模块自动配置：引入 matrix-app-iam jar 即自动生效，app 无需任何手动扫描配置。
 *
 * <p>各声明只覆盖本模块包，不碰 com.sfi.matrix.boot（框架走自己的自动配置）。</p>
 *
 * @author lianghang
 */
@AutoConfiguration
public class IamAutoConfiguration {

    /**
     * scaffold 只提供 PasswordPolicyValidator 类、未自动装配，业务侧补一个 Bean。
     * 密码强度规则仍由 scaffold 的 SecurityProperties.password-policy 驱动。
     */
    @Bean
    @ConditionalOnMissingBean(PasswordPolicyValidator.class)
    public PasswordPolicyValidator passwordPolicyValidator(SecurityProperties securityProperties) {
        return new PasswordPolicyValidator(securityProperties.getPasswordPolicy());
    }
}
