package com.sfi.matrix.app.goods.constant;

/**
 * 商品服务常量：权限码、商品类型、库存动作与业务域。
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

    // ==================== 内容块展示位置 ====================

    /** 轮播图：商品主图轮播区 */
    public static final String BLOCK_SCENE_GALLERY = "GALLERY";
    /** 信息介绍：详情页图文正文区 */
    public static final String BLOCK_SCENE_DETAIL = "DETAIL";

    // ==================== 内容块类型 ====================

    public static final String BLOCK_TYPE_IMAGE = "IMAGE";
    public static final String BLOCK_TYPE_VIDEO = "VIDEO";
    public static final String BLOCK_TYPE_TEXT = "TEXT";
    public static final String BLOCK_TYPE_HTML = "HTML";

    // ==================== 业务域：订单 / 进销存 ====================

    /** 订单域：锁定按订单号定位预占单，库房与数量在下单时确定。 */
    public static final String BIZ_DOMAIN_ORDER = "ORDER";
    /** 进销存域：入/出/调/盘为独立单据，库房与数量由单据明细给出。 */
    public static final String BIZ_DOMAIN_INV = "INV";

    // ==================== 库存动作 ====================

    public static final String ACTION_IN = "IN";
    public static final String ACTION_OUT = "OUT";
    public static final String ACTION_LOCK = "LOCK";
    public static final String ACTION_UNLOCK = "UNLOCK";
    public static final String ACTION_CONFIRM = "CONFIRM";
    /** 撤销核销：已核销订单退回未付款，实物回仓并重新锁定给该订单。 */
    public static final String ACTION_UNCONFIRM = "UNCONFIRM";
    public static final String ACTION_CANCEL = "CANCEL";
    public static final String ACTION_REFUND = "REFUND";
    public static final String ACTION_TRANSFER_OUT = "TRANSFER_OUT";
    public static final String ACTION_TRANSFER_IN = "TRANSFER_IN";
    public static final String ACTION_CHECK = "CHECK";

    // ==================== 预占单状态 ====================

    /** 待核销：下单锁定后处于此状态，可改数量、可核销、可取消。 */
    public static final String RESERVE_PENDING = "PENDING";
    /** 已核销：支付后锁定转为真实出库，不可再改数量或取消。 */
    public static final String RESERVE_CONFIRMED = "CONFIRMED";
    /** 已撤销核销：核销后退回未付款，实物回仓并重新锁定给该订单，可再次核销。 */
    public static final String RESERVE_UNCONFIRMED = "UNCONFIRMED";
    /** 已取消：订单取消，锁定已归还可售。 */
    public static final String RESERVE_CANCELLED = "CANCELLED";
    /** 已退款：已核销的订单退款，实物已还原在库。 */
    public static final String RESERVE_REFUNDED = "REFUNDED";
}
