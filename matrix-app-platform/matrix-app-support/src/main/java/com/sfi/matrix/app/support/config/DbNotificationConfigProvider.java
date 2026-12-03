package com.sfi.matrix.app.support.config;

import com.sfi.conflux.common.exception.GatewayException;
import com.sfi.conflux.common.util.JsonUtils;
import com.sfi.conflux.notify.config.NotificationConfig;
import com.sfi.conflux.notify.config.NotificationConfigProvider;
import com.sfi.conflux.notify.exception.NotificationErrorCode;
import com.sfi.matrix.app.support.entity.SysConfig;
import com.sfi.matrix.app.support.repository.SysConfigRepository;
import com.sfi.matrix.app.support.service.ConfigService;
import com.sfi.matrix.boot.core.identity.LoginContext;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 通知渠道配置源：从 config 中心读取，覆盖 conflux-notify starter 的 yml 默认实现。
 *
 * <p>配置坐标（与文件渠道 {@code conflux.file.*} 同构）：
 * group = {@code conflux.notify.{configId}}，key = {@code channelCode}，
 * value = {@link NotificationConfig} 的 JSON（明文落库，敏感字段由 needEncrypt 出口脱敏）。</p>
 *
 * <p>消息发送由后台任务/异步线程触发，常无登录态；此时按平台租户读取配置
 * （{@code LoginContext.currentTenantIdOrNull()} 为 null 时 ConfigService 回落平台），
 * 与 DbFileConfigProvider 口径一致。</p>
 *
 * <p>用 {@code @Component} 注册，starter 的 {@code @ConditionalOnMissingBean(NotificationConfigProvider.class)}
 * 自动让位，无需改 conflux 源码。</p>
 *
 * @author lianghang
 */
@Component
public class DbNotificationConfigProvider implements NotificationConfigProvider {

    private static final String GROUP_PREFIX = "conflux.notify.";

    private final ConfigService configService;
    private final SysConfigRepository configRepository;

    public DbNotificationConfigProvider(ConfigService configService, SysConfigRepository configRepository) {
        this.configService = configService;
        this.configRepository = configRepository;
    }

    @Override
    public NotificationConfig getConfig(String configId, String channelCode) {
        String json = configService.get(GROUP_PREFIX + configId, channelCode, LoginContext.currentTenantIdOrNull());
        if (json == null) {
            throw new GatewayException(NotificationErrorCode.CONFIG_MISSING,
                    "通知配置缺失: configId={}, channelCode={}", configId, channelCode);
        }
        try {
            NotificationConfig cfg = JsonUtils.fromJson(json, NotificationConfig.class);
            if (cfg == null) {
                throw new IllegalArgumentException("解析结果为空");
            }
            cfg.setConfigId(configId);
            cfg.setChannelCode(channelCode);
            return cfg;
        } catch (Exception e) {
            throw new GatewayException(NotificationErrorCode.CONFIG_MISSING,
                    "通知配置解析失败: configId=" + configId + ", channelCode=" + channelCode, e);
        }
    }

    /**
     * 枚举全部已配置渠道：遍历 config 表 conflux.notify.* 分组。
     * 供启动预热与前端配置列表使用；无配置时返回空列表（不 fail-fast，避免无渠道时启动失败）。
     */
    @Override
    public List<NotificationConfig> allConfigs() {
        List<SysConfig> rows = configRepository.findByConfigGroupStartingWithAndDeletedFalse(GROUP_PREFIX);
        List<NotificationConfig> result = new ArrayList<>();
        for (SysConfig c : rows) {
            try {
                NotificationConfig cfg = JsonUtils.fromJson(c.getConfigValue(), NotificationConfig.class);
                if (cfg == null) {
                    continue;
                }
                cfg.setConfigId(c.getConfigGroup().substring(GROUP_PREFIX.length()));
                cfg.setChannelCode(c.getConfigKey());
                result.add(cfg);
            } catch (Exception ignored) {
                // 单条坏配置不阻断整体枚举
            }
        }
        return Collections.unmodifiableList(result);
    }
}
