package com.sfi.matrix;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 公墓系统启动类（可独立部署的 app）。
 *
 * <p>本类置于根包 {@code com.sfi.matrix}，@SpringBootApplication 默认组件扫描
 * 覆盖 boot（框架）与 app（业务）全部子包；各能力模块的 Entity/Repository
 * 由框架层 DataJpaAutoConfiguration 统一扫描 {@code com.sfi.matrix.boot}，
 * 业务实体由各模块自动配置扫描自身包。本类不带手写扫描注解。</p>
 *
 * <p>当前阶段公墓核心业务（墓区 / 墓位 / 寄存）尚未实现，本 app 提供平台基座：
 * 登录、租户、用户、角色、菜单、数据权限、字典参数、审计日志。</p>
 *
 * @author lianghang
 */
@SpringBootApplication
public class CemeteryApplication {

    public static void main(String[] args) {
        SpringApplication.run(CemeteryApplication.class, args);
    }
}
