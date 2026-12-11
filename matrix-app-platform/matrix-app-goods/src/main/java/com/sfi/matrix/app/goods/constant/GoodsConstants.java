package com.sfi.matrix.app.goods.constant;

/**
 * 商品服务常量：权限码、商品类型、库存动作。
 *
 * @author lianghang
 */
public final class GoodsConstants {

    private GoodsConstants() {}

    // ==================== 权限码（二分：读 / 写）====================

    public static final String PERM_GOODS_READ = "goods:read";
    public static final String PERM_GOODS_WRITE = "goods:write";

    // ==================== 商品类型 ====================

    public static final String GOODS_TYPE_GOODS = "GOODS";
    public static final String GOODS_TYPE_SERVICE = "SERVICE";

    // ==================== 库存动作 ====================

    public static final String ACTION_IN = "IN";
    public static final String ACTION_LOCK = "LOCK";
    public static final String ACTION_UNLOCK = "UNLOCK";
    public static final String ACTION_OUTBOUND = "OUTBOUND";
    public static final String ACTION_RESTORE = "RESTORE";
    public static final String ACTION_ADJUST = "ADJUST";
}
