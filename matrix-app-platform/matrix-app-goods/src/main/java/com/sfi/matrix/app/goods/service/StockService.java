package com.sfi.matrix.app.goods.service;

import com.sfi.matrix.app.goods.constant.GoodsConstants;
import com.sfi.matrix.app.goods.entity.Goods;
import com.sfi.matrix.app.goods.entity.Sku;
import com.sfi.matrix.app.goods.entity.Stock;
import com.sfi.matrix.app.goods.entity.StockFlow;
import com.sfi.matrix.app.goods.entity.StockReservation;
import com.sfi.matrix.app.goods.repository.GoodsRepository;
import com.sfi.matrix.app.goods.repository.SkuRepository;
import com.sfi.matrix.app.goods.repository.StockFlowRepository;
import com.sfi.matrix.app.goods.repository.StockRepository;
import com.sfi.matrix.app.goods.repository.StockReservationRepository;
import com.sfi.matrix.boot.core.exception.BizException;
import com.sfi.matrix.boot.core.exception.GlobalErrorCode;
import com.sfi.matrix.boot.core.identity.LoginContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 库存服务：全系统唯一改库存的入口。
 *
 * <p>分两个业务域：订单域按订单号定位预占单，锁定、核销、撤销核销、取消、退款各自按状态机流转，
 * 库房与数量在锁定时确定，后续动作无需重复传递；进销存域的入/出/调/盘是独立单据，
 * 库房与数量由单据明细给出，两域互不写对方的数据。</p>
 *
 * <p>并发控制：所有改库存动作先对 SKU × 仓库 的台账行取悲观写锁，把同一库存的变更串行化；
 * 台账条件更新把不变量写进 where 作为第二道防线，预占单数量变更带 rev 乐观锁。
 * 流水只增不删，记录业务域、动作、变动量与变动后快照，按业务单号可追溯。</p>
 *
 * @author lianghang
 */
@Service
public class StockService {

    private final StockRepository stockRepository;
    private final StockFlowRepository flowRepository;
    private final SkuRepository skuRepository;
    private final GoodsRepository goodsRepository;
    private final StockReservationRepository reservationRepository;

    public StockService(StockRepository stockRepository, StockFlowRepository flowRepository,
                        SkuRepository skuRepository, GoodsRepository goodsRepository,
                        StockReservationRepository reservationRepository) {
        this.stockRepository = stockRepository;
        this.flowRepository = flowRepository;
        this.skuRepository = skuRepository;
        this.goodsRepository = goodsRepository;
        this.reservationRepository = reservationRepository;
    }

    // ==================== 订单域：按订单号定位预占单 ====================

    /**
     * 下单或改数量：把该订单在该 SKU 的锁定量设为目标值。
     * 目标值与当前值的差额为正时补锁、为负时释放、相等时幂等不变。
     * 待核销与已撤销核销（未付款）状态可改数量，其余状态报错。
     */
    @Transactional(rollbackFor = Exception.class)
    public void reserve(String orderNo, Long skuId, Long warehouseId, BigDecimal targetQty) {
        requireNonNegative(targetQty, "目标锁定量不能为负");
        requireOrderNo(orderNo);
        requireGoodsSku(skuId);
        String tenantId = LoginContext.currentTenantId();

        Stock stock = lockStock(skuId, warehouseId, tenantId);
        StockReservation reservation = reservationRepository
                .findByTenantIdAndOrderNoAndSkuId(tenantId, orderNo, skuId).orElse(null);

        if (reservation != null && !isEditableStatus(reservation.getStatus())) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "预占单当前状态不允许改数量");
        }
        BigDecimal current = reservation == null ? BigDecimal.ZERO : reservation.getQuantity();
        int delta = targetQty.compareTo(current);
        if (delta == 0) {
            return;
        }

        if (delta > 0) {
            BigDecimal add = targetQty.subtract(current);
            if (stockRepository.lock(stock.getId(), tenantId, add) == 0) {
                throw BizException.of(GlobalErrorCode.BAD_REQUEST, "库存不足，无法锁定");
            }
            recordFlowOrder(GoodsConstants.ACTION_LOCK, add.negate(), orderNo, skuId, warehouseId, tenantId);
        } else {
            BigDecimal sub = current.subtract(targetQty);
            if (stockRepository.unlock(stock.getId(), tenantId, sub) == 0) {
                throw BizException.of(GlobalErrorCode.BAD_REQUEST, "锁定量不足，无法释放");
            }
            recordFlowOrder(GoodsConstants.ACTION_UNLOCK, sub, orderNo, skuId, warehouseId, tenantId);
        }

        if (reservation == null) {
            StockReservation created = new StockReservation();
            created.setTenantId(tenantId);
            created.setOrderNo(orderNo);
            created.setSkuId(skuId);
            created.setWarehouseId(warehouseId);
            created.setQuantity(targetQty);
            created.setStatus(GoodsConstants.RESERVE_PENDING);
            reservationRepository.saveAndFlush(created);
        } else if (targetQty.signum() == 0) {
            if (reservationRepository.changeStatus(reservation.getId(), tenantId,
                    GoodsConstants.RESERVE_PENDING, GoodsConstants.RESERVE_CANCELLED) == 0) {
                throw BizException.of(GlobalErrorCode.CONFLICT, "预占单状态已变更");
            }
        } else if (reservationRepository.setQuantity(reservation.getId(), tenantId, targetQty,
                reservation.getRev(), reservation.getStatus()) == 0) {
            throw BizException.of(GlobalErrorCode.CONFLICT, "预占单数量已被并发修改");
        }
    }

    /**
     * 结算核销：把该订单在该 SKU 的锁定转为真实出库。
     * 核销数量取预占单自己的锁定量，调用方不传数量与库房。
     * 待核销/已撤销核销（重新支付）→已核销；已核销/已退款幂等返回；已取消/无预占单报错。
     */
    @Transactional(rollbackFor = Exception.class)
    public void confirm(String orderNo, Long skuId) {
        String tenantId = LoginContext.currentTenantId();
        StockReservation reservation = requireReservation(orderNo, skuId, tenantId);
        if (GoodsConstants.RESERVE_CONFIRMED.equals(reservation.getStatus())
                || GoodsConstants.RESERVE_REFUNDED.equals(reservation.getStatus())) {
            return;
        }
        if (!GoodsConstants.RESERVE_PENDING.equals(reservation.getStatus())
                && !GoodsConstants.RESERVE_UNCONFIRMED.equals(reservation.getStatus())) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "预占单当前状态不允许核销");
        }

        Stock stock = lockStock(skuId, reservation.getWarehouseId(), tenantId);
        BigDecimal n = reservation.getQuantity();
        if (n.signum() > 0
                && stockRepository.outboundFromLock(stock.getId(), tenantId, n) == 0) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "锁定量不足，无法结算出库");
        }
        if (reservationRepository.changeStatus(reservation.getId(), tenantId,
                reservation.getStatus(), GoodsConstants.RESERVE_CONFIRMED) == 0) {
            throw BizException.of(GlobalErrorCode.CONFLICT, "预占单状态已变更");
        }
        if (n.signum() > 0) {
            recordFlowOrder(GoodsConstants.ACTION_CONFIRM, n.negate(), orderNo,
                    skuId, reservation.getWarehouseId(), tenantId);
        }
    }

    /**
     * 撤销核销：把已核销订单退回未付款，实物回仓并重新锁定给该订单。
     * 在库 += n 且锁定 += n，可售量不变，订单可直接再次核销（重新支付）。
     * 已核销→已撤销核销；已撤销核销幂等返回；未核销/已取消/已退款/无预占单报错。
     */
    @Transactional(rollbackFor = Exception.class)
    public void unconfirm(String orderNo, Long skuId) {
        String tenantId = LoginContext.currentTenantId();
        StockReservation reservation = requireReservation(orderNo, skuId, tenantId);
        if (GoodsConstants.RESERVE_UNCONFIRMED.equals(reservation.getStatus())) {
            return;
        }
        if (!GoodsConstants.RESERVE_CONFIRMED.equals(reservation.getStatus())) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "预占单当前状态不允许撤销核销");
        }

        Stock stock = lockStock(skuId, reservation.getWarehouseId(), tenantId);
        BigDecimal n = reservation.getQuantity();
        if (n.signum() > 0
                && stockRepository.restoreToLock(stock.getId(), tenantId, n) == 0) {
            throw BizException.of(GlobalErrorCode.SYSTEM_ERROR, "撤销核销回仓失败");
        }
        if (reservationRepository.changeStatus(reservation.getId(), tenantId,
                GoodsConstants.RESERVE_CONFIRMED, GoodsConstants.RESERVE_UNCONFIRMED) == 0) {
            throw BizException.of(GlobalErrorCode.CONFLICT, "预占单状态已变更");
        }
        if (n.signum() > 0) {
            recordFlowOrder(GoodsConstants.ACTION_UNCONFIRM, n, orderNo,
                    skuId, reservation.getWarehouseId(), tenantId);
        }
    }

    /**
     * 取消订单：释放该订单在该 SKU 的全部锁定，归还可售量。
     * 待核销/已撤销核销→已取消；已取消/已退款幂等返回；已核销/无预占单报错（已核销应走退款或撤销核销）。
     */
    @Transactional(rollbackFor = Exception.class)
    public void cancel(String orderNo, Long skuId) {
        String tenantId = LoginContext.currentTenantId();
        StockReservation reservation = requireReservation(orderNo, skuId, tenantId);
        if (GoodsConstants.RESERVE_CANCELLED.equals(reservation.getStatus())
                || GoodsConstants.RESERVE_REFUNDED.equals(reservation.getStatus())) {
            return;
        }
        if (!GoodsConstants.RESERVE_PENDING.equals(reservation.getStatus())
                && !GoodsConstants.RESERVE_UNCONFIRMED.equals(reservation.getStatus())) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "预占单当前状态不允许取消，已核销请走退款或撤销核销");
        }

        Stock stock = lockStock(skuId, reservation.getWarehouseId(), tenantId);
        BigDecimal n = reservation.getQuantity();
        if (n.signum() > 0 && stockRepository.unlock(stock.getId(), tenantId, n) == 0) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "锁定量不足，无法释放");
        }
        if (reservationRepository.changeStatus(reservation.getId(), tenantId,
                reservation.getStatus(), GoodsConstants.RESERVE_CANCELLED) == 0) {
            throw BizException.of(GlobalErrorCode.CONFLICT, "预占单状态已变更");
        }
        if (n.signum() > 0) {
            recordFlowOrder(GoodsConstants.ACTION_CANCEL, n, orderNo,
                    skuId, reservation.getWarehouseId(), tenantId);
        }
    }

    /**
     * 退款还原：把已核销订单的实物还原在库，货回原仓。
     * 数量为预占单核销时的锁定量。已核销→已退款；已退款幂等返回；其余状态/无预占单报错。
     */
    @Transactional(rollbackFor = Exception.class)
    public void refund(String orderNo, Long skuId) {
        String tenantId = LoginContext.currentTenantId();
        StockReservation reservation = requireReservation(orderNo, skuId, tenantId);
        if (GoodsConstants.RESERVE_REFUNDED.equals(reservation.getStatus())) {
            return;
        }
        if (!GoodsConstants.RESERVE_CONFIRMED.equals(reservation.getStatus())) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "预占单当前状态不允许退款");
        }

        Stock stock = lockStock(skuId, reservation.getWarehouseId(), tenantId);
        BigDecimal n = reservation.getQuantity();
        if (n.signum() > 0 && stockRepository.restore(stock.getId(), tenantId, n) == 0) {
            throw BizException.of(GlobalErrorCode.SYSTEM_ERROR, "退款还原失败");
        }
        if (reservationRepository.changeStatus(reservation.getId(), tenantId,
                GoodsConstants.RESERVE_CONFIRMED, GoodsConstants.RESERVE_REFUNDED) == 0) {
            throw BizException.of(GlobalErrorCode.CONFLICT, "预占单状态已变更");
        }
        if (n.signum() > 0) {
            recordFlowOrder(GoodsConstants.ACTION_REFUND, n, orderNo,
                    skuId, reservation.getWarehouseId(), tenantId);
        }
    }

    /** 批量核销：整批一个事务，按订单号 + SKU 排序取锁，固定加锁顺序防死锁。 */
    @Transactional(rollbackFor = Exception.class)
    public void confirmBatch(List<ConfirmItem> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        List<ConfirmItem> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparing(ConfirmItem::getOrderNo).thenComparing(ConfirmItem::getSkuId));
        for (ConfirmItem item : sorted) {
            confirm(item.getOrderNo(), item.getSkuId());
        }
    }

    /** 批量核销项：订单号 + SKU。 */
    public static class ConfirmItem {
        private final String orderNo;
        private final Long skuId;

        public ConfirmItem(String orderNo, Long skuId) {
            this.orderNo = orderNo;
            this.skuId = skuId;
        }

        public String getOrderNo() { return orderNo; }
        public Long getSkuId() { return skuId; }
    }

    // ==================== 进销存域：独立单据 ====================

    /** 入库单：在库 += n。同一单据 + SKU + 仓库重复提交幂等。 */
    @Transactional(rollbackFor = Exception.class)
    public void inbound(String bizNo, Long skuId, Long warehouseId, BigDecimal n) {
        requirePositive(n);
        requireBizNo(bizNo);
        requireGoodsSku(skuId);
        String tenantId = LoginContext.currentTenantId();
        String idemKey = idemKeyInv(bizNo, GoodsConstants.ACTION_IN, skuId, warehouseId);
        Stock stock = stockForWrite(skuId, warehouseId, tenantId, true);
        if (alreadyDone(idemKey, tenantId)) {
            return;
        }
        if (stockRepository.inbound(stock.getId(), tenantId, n) == 0) {
            throw BizException.of(GlobalErrorCode.SYSTEM_ERROR, "入库失败");
        }
        recordFlowInv(GoodsConstants.ACTION_IN, n, bizNo, skuId, warehouseId, tenantId, idemKey);
    }

    /** 出库单：在库 -= n，守卫可售量 ≥ n，不碰订单锁定量。 */
    @Transactional(rollbackFor = Exception.class)
    public void outbound(String bizNo, Long skuId, Long warehouseId, BigDecimal n) {
        requirePositive(n);
        requireBizNo(bizNo);
        requireGoodsSku(skuId);
        String tenantId = LoginContext.currentTenantId();
        String idemKey = idemKeyInv(bizNo, GoodsConstants.ACTION_OUT, skuId, warehouseId);
        Stock stock = stockForWrite(skuId, warehouseId, tenantId, false);
        if (alreadyDone(idemKey, tenantId)) {
            return;
        }
        if (stockRepository.outboundDirect(stock.getId(), tenantId, n) == 0) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "可售库存不足，无法出库");
        }
        recordFlowInv(GoodsConstants.ACTION_OUT, n.negate(), bizNo, skuId, warehouseId, tenantId, idemKey);
    }

    /** 调拨单：源仓出、目标仓入，两行按 id 顺序加锁防死锁，整单一个事务。 */
    @Transactional(rollbackFor = Exception.class)
    public void transfer(String bizNo, Long skuId, Long fromWarehouseId, Long toWarehouseId, BigDecimal n) {
        requirePositive(n);
        requireBizNo(bizNo);
        if (fromWarehouseId.equals(toWarehouseId)) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "调拨源仓与目标仓不能相同");
        }
        requireGoodsSku(skuId);
        String tenantId = LoginContext.currentTenantId();
        String outKey = idemKeyInv(bizNo, GoodsConstants.ACTION_TRANSFER_OUT, skuId, fromWarehouseId);
        String inKey = idemKeyInv(bizNo, GoodsConstants.ACTION_TRANSFER_IN, skuId, toWarehouseId);

        Stock from = ensureStock(skuId, fromWarehouseId, tenantId);
        Stock to = ensureStock(skuId, toWarehouseId, tenantId);
        Stock first = from.getId() < to.getId() ? from : to;
        Stock second = from.getId() < to.getId() ? to : from;
        lockById(first.getId(), tenantId);
        lockById(second.getId(), tenantId);
        if (alreadyDone(outKey, tenantId)) {
            return;
        }
        if (stockRepository.outboundDirect(from.getId(), tenantId, n) == 0) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "源仓可售库存不足，无法调拨");
        }
        if (stockRepository.inbound(to.getId(), tenantId, n) == 0) {
            throw BizException.of(GlobalErrorCode.SYSTEM_ERROR, "目标仓入库失败");
        }
        recordFlowInv(GoodsConstants.ACTION_TRANSFER_OUT, n.negate(), bizNo, skuId, fromWarehouseId, tenantId, outKey);
        recordFlowInv(GoodsConstants.ACTION_TRANSFER_IN, n, bizNo, skuId, toWarehouseId, tenantId, inKey);
    }

    /** 盘点单：把在库量调整为实盘量，差额即损益；实盘量不得低于锁定量。 */
    @Transactional(rollbackFor = Exception.class)
    public void check(String bizNo, Long skuId, Long warehouseId, BigDecimal actualQty) {
        requireNonNegative(actualQty, "实盘数量不能为负");
        requireBizNo(bizNo);
        requireGoodsSku(skuId);
        String tenantId = LoginContext.currentTenantId();
        String idemKey = idemKeyInv(bizNo, GoodsConstants.ACTION_CHECK, skuId, warehouseId);
        Stock stock = stockForWrite(skuId, warehouseId, tenantId, false);
        if (alreadyDone(idemKey, tenantId)) {
            return;
        }
        BigDecimal delta = actualQty.subtract(stock.getQuantity());
        if (delta.signum() == 0) {
            return;
        }
        if (stockRepository.adjust(stock.getId(), tenantId, delta) == 0) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "实盘数量不得低于已锁定量");
        }
        recordFlowInv(GoodsConstants.ACTION_CHECK, delta, bizNo, skuId, warehouseId, tenantId, idemKey);
    }

    // ==================== 内部 ====================

    /** 台账行悲观写锁：所有库存动作先取锁，把同一 SKU × 仓库的变更串行化。 */
    private Stock lockStock(Long skuId, Long warehouseId, String tenantId) {
        Stock stock = requireStock(skuId, warehouseId, tenantId);
        return lockById(stock.getId(), tenantId);
    }

    private Stock lockById(Long id, String tenantId) {
        return stockRepository.findForUpdate(id, tenantId)
                .orElseThrow(() -> BizException.of(GlobalErrorCode.NOT_FOUND, "库存记录不存在"));
    }

    /** 取台账用于写入；createIfMissing 仅入库单为真，其余入口要求台账已存在。 */
    private Stock stockForWrite(Long skuId, Long warehouseId, String tenantId, boolean createIfMissing) {
        if (createIfMissing) {
            ensureStock(skuId, warehouseId, tenantId);
        }
        return lockStock(skuId, warehouseId, tenantId);
    }

    /** 取或建台账：入库与调拨目标仓允许台账尚不存在，首次写入时创建零余额台账。 */
    private Stock ensureStock(Long skuId, Long warehouseId, String tenantId) {
        Stock existing = stockRepository.findBySkuIdAndWarehouseId(skuId, warehouseId).orElse(null);
        if (existing != null) {
            return existing;
        }
        Stock created = new Stock();
        created.setTenantId(tenantId);
        created.setSkuId(skuId);
        created.setWarehouseId(warehouseId);
        created.setQuantity(BigDecimal.ZERO);
        created.setLockedQty(BigDecimal.ZERO);
        return stockRepository.saveAndFlush(created);
    }

    private Stock requireStock(Long skuId, Long warehouseId, String tenantId) {
        return stockRepository.findBySkuIdAndWarehouseId(skuId, warehouseId)
                .orElseThrow(() -> BizException.of(GlobalErrorCode.NOT_FOUND, "库存记录不存在，请先入库"));
    }

    private StockReservation requireReservation(String orderNo, Long skuId, String tenantId) {
        requireOrderNo(orderNo);
        return reservationRepository.findByTenantIdAndOrderNoAndSkuId(tenantId, orderNo, skuId)
                .orElseThrow(() -> BizException.of(GlobalErrorCode.NOT_FOUND, "预占单不存在，不能执行该操作"));
    }

    /** 可改数量的状态：待核销（首次下单）与已撤销核销（退回未付款）。 */
    private static boolean isEditableStatus(String status) {
        return GoodsConstants.RESERVE_PENDING.equals(status)
                || GoodsConstants.RESERVE_UNCONFIRMED.equals(status);
    }

    /** 订单域流水：幂等由预占单状态机保证，流水键用唯一值只做记账。 */
    private void recordFlowOrder(String action, BigDecimal changeQty, String orderNo,
                                 Long skuId, Long warehouseId, String tenantId) {
        String idemKey = GoodsConstants.BIZ_DOMAIN_ORDER + ":" + UUID.randomUUID().toString();
        saveFlow(GoodsConstants.BIZ_DOMAIN_ORDER, action, changeQty, orderNo,
                skuId, warehouseId, tenantId, idemKey);
    }

    /** 进销存域流水：单据 + 动作 + SKU + 仓库唯一，重复提交同一单据命中幂等。 */
    private void recordFlowInv(String action, BigDecimal changeQty, String bizNo,
                               Long skuId, Long warehouseId, String tenantId, String idemKey) {
        saveFlow(GoodsConstants.BIZ_DOMAIN_INV, action, changeQty, bizNo,
                skuId, warehouseId, tenantId, idemKey);
    }

    private void saveFlow(String bizDomain, String action, BigDecimal changeQty, String bizNo,
                          Long skuId, Long warehouseId, String tenantId, String idemKey) {
        Stock stock = stockRepository.findBySkuIdAndWarehouseId(skuId, warehouseId).orElse(null);
        StockFlow flow = new StockFlow();
        flow.setBizDomain(bizDomain);
        flow.setAction(action);
        flow.setChangeQty(changeQty);
        flow.setBizNo(bizNo);
        flow.setSkuId(skuId);
        flow.setWarehouseId(warehouseId);
        flow.setTenantId(tenantId);
        flow.setIdemKey(idemKey);
        if (stock != null) {
            flow.setAfterQuantity(stock.getQuantity());
            flow.setAfterLockedQty(stock.getLockedQty());
        }
        flowRepository.saveAndFlush(flow);
    }

    private String idemKeyInv(String bizNo, String action, Long skuId, Long warehouseId) {
        return GoodsConstants.BIZ_DOMAIN_INV + ":" + bizNo + ":" + action + ":" + skuId + ":" + warehouseId;
    }

    private boolean alreadyDone(String idemKey, String tenantId) {
        return flowRepository.findByIdemKey(idemKey)
                .filter(f -> tenantId.equals(f.getTenantId())).isPresent();
    }

    private void requireGoodsSku(Long skuId) {
        Sku sku = skuRepository.findById(skuId)
                .orElseThrow(() -> BizException.of(GlobalErrorCode.NOT_FOUND, "SKU 不存在"));
        Goods goods = goodsRepository.findById(sku.getGoodsId())
                .orElseThrow(() -> BizException.of(GlobalErrorCode.NOT_FOUND, "商品不存在"));
        if (!GoodsConstants.GOODS_TYPE_GOODS.equals(goods.getGoodsType())) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "服务类商品无库存，不可操作库存");
        }
    }

    private static void requirePositive(BigDecimal n) {
        if (n == null || n.signum() <= 0) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "数量必须大于 0");
        }
    }

    private static void requireNonNegative(BigDecimal n, String message) {
        if (n == null || n.signum() < 0) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, message);
        }
    }

    private static void requireBizNo(String bizNo) {
        if (bizNo == null || bizNo.isEmpty()) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "业务单号不能为空");
        }
    }

    private static void requireOrderNo(String orderNo) {
        if (orderNo == null || orderNo.isEmpty()) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "订单号不能为空");
        }
    }
}
