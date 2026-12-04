package com.sfi.matrix.app.support.constant;

/**
 * support 全局常量：缓存名与权限点集中定义，避免字面量散落。
 *
 * <p>权限点值与 iam 端已播种的菜单保持一致（platform:dict:list / platform:config:list），
 * 写操作新增细粒度权限由 PlatformInitializer 同步播种。</p>
 *
 * @author lianghang
 */
public final class SupportConstants {

    private SupportConstants() {
    }

    // ===== 缓存名（matrix-boot-starter-cache 两级缓存）=====
    /** 字典列表缓存：key = 租户ID */
    public static final String CACHE_DICT = "support:dict";
    /** 字典选项取值缓存：key = 租户ID + 字典编码 */
    public static final String CACHE_DICT_OPTION = "support:dictOption";
    /** 系统参数缓存：key = 租户ID + 分组 + 参数键 */
    public static final String CACHE_CONFIG = "support:config";
    /** 系统参数分组列表缓存：key = 租户ID + 分组 */
    public static final String CACHE_CONFIG_GROUP = "support:configGroup";
    /** 默认配置分组（未指定 group 的参数归此组） */
    public static final String CONFIG_GROUP_DEFAULT = "DEFAULT";
    /** 敏感参数对外占位符：出口不暴露真实值，是否敏感由 needEncrypt 字段判定 */
    public static final String SECRET_PLACEHOLDER = "******";

    // ===== 平台管理权限点 sys_menu.permission（URL 权限拦截用）=====
    /** 字典管理（读：列表/详情/选项） */
    public static final String PERM_DICT = "platform:dict:list";
    /** 字典维护（写：新增/修改/删除） */
    public static final String PERM_DICT_SAVE = "platform:dict:save";
    /** 参数管理（读：列表/详情/取值） */
    public static final String PERM_CONFIG = "platform:config:list";
    /** 参数维护（写：新增/修改/删除） */
    public static final String PERM_CONFIG_SAVE = "platform:config:save";
    /** 敏感参数（读明文/改值与标志，独立权限点 + 审计） */
    public static final String PERM_CONFIG_SECRET = "platform:config:secret";
    /** 文件管理（读：取访问地址） */
    public static final String PERM_FILE = "platform:file:list";
    /** 文件维护（写：上传/删除） */
    public static final String PERM_FILE_SAVE = "platform:file:save";
    /** 消息中心（读：模板/消息记录/消息配置/站内信） */
    public static final String PERM_MESSAGE = "platform:message:list";
    /** 消息中心维护（写：模板/消息/配置/发送） */
    public static final String PERM_MESSAGE_SAVE = "platform:message:save";
    /** 定时任务管理（读：任务列表/执行日志） */
    public static final String PERM_JOB = "platform:job:list";
    /** 定时任务维护（写：改cron/启停/立即触发） */
    public static final String PERM_JOB_SAVE = "platform:job:save";
    /** 通知公告（读：公告列表/已读统计） */
    public static final String PERM_NOTICE = "platform:notice:list";
    /** 通知公告维护（写：发布/撤回/置顶/删除） */
    public static final String PERM_NOTICE_SAVE = "platform:notice:save";
    /** 数据变更痕迹（读：痕迹列表/详情） */
    public static final String PERM_CHANGE_LOG = "platform:change-log:list";
}
