package com.sfi.matrix.app.goods.service;

import com.sfi.matrix.app.goods.constant.GoodsConstants;
import com.sfi.matrix.app.goods.entity.Goods;
import com.sfi.matrix.app.goods.entity.Sku;
import com.sfi.matrix.app.goods.entity.Stock;
import com.sfi.matrix.app.goods.entity.StockFlow;
import com.sfi.matrix.app.goods.repository.GoodsRepository;
import com.sfi.matrix.app.goods.repository.SkuRepository;
import com.sfi.matrix.app.goods.repository.StockFlowRepository;
import com.sfi.matrix.app.goods.repository.StockRepository;
import com.sfi.matrix.boot.core.exception.BizException;
import com.sfi.matrix.boot.core.exception.GlobalErrorCode;
import com.sfi.matrix.boot.core.identity.LoginContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * 库存服务：全系统唯一改库存的入口。
 *
 * <p><b>不变量</b>：0 ≤ lockedQty ≤ quantity，可售量 = quantity − lockedQty ≥ 0。
 * 每个条件更新把这条写进 where，影响行数 0 即守卫失败，抛异常回滚。</p>
 *
 * <p><b>幂等</b>：每次操作带 idemKey，流水表按 (tenantId, idemKey, deleted) 唯一。
 * 操作前先查已有流水，命中直接返回；数据库唯一键作最终兜底，低并发场景足够。</p>
 *
 * <p><b>服务拦截</b>：入口校验 SKU 所属商品为 GOODS 类型；SERVICE 无库存，一律拒绝。</p>
 *
 * <p><b>批量防死锁</b>：多 SKU 操作按 skuId 排序后逐个执行，固定加锁顺序。</p>
 *
 * @author lianghang
 */
@Service
public class StockService {

    private final StockRepository stockRepository;
    private final StockFlowRepository flowRepository;
    private final SkuRepository skuRepository;
    private final GoodsRepository goodsRepository;

    public StockService(StockRepository stockRepository, StockFlowRepository flowRepository,
                        SkuRepository skuRepository, GoodsRepository goodsRepository) {
        this.stockRepository = stockRepository;
        this.flowRepository = flowRepository;
        this.skuRepository = skuRepository;
        this.goodsRepository = goodsRepository;
    }

    /** 入库：quantity += n。 */
    @Transactional(rollbackFor = Exception.class)
    public void inbound(Long skuId, Long warehouseId, BigDecimal n, String bizNo, String idemKey) {
        requirePositive(n);
        requireGoodsSku(skuId);
        execute(skuId, warehouseId, n, bizNo, idemKey, GoodsConstants.ACTION_IN, true,
                (id, tenant) -> stockRepository.inbound(id, tenant, n));
    }

    /** 锁定（下单预占）：quantity 不变，lockedQty += n，前提可用量 ≥ n。 */
    @Transactional(rollbackFor = Exception.class)
    public void lock(Long skuId, Long warehouseId, BigDecimal n, String bizNo, String idemKey) {
        requirePositive(n);
        requireGoodsSku(skuId);
        execute(skuId, warehouseId, n, bizNo, idemKey, GoodsConstants.ACTION_LOCK, false,
                (id, tenant) -> stockRepository.lock(id, tenant, n),
                () -> BizException.of(GlobalErrorCode.BAD_REQUEST, "库存不足，无法锁定"), n.negate());
    }

    /** 解锁（未发货取消）：lockedQty -= n，前提 lockedQty ≥ n。 */
    @Transactional(rollbackFor = Exception.class)
    public void unlock(Long skuId, Long warehouseId, BigDecimal n, String bizNo, String idemKey) {
        requirePositive(n);
        requireGoodsSku(skuId);
        execute(skuId, warehouseId, n, bizNo, idemKey, GoodsConstants.ACTION_UNLOCK, false,
                (id, tenant) -> stockRepository.unlock(id, tenant, n),
                () -> BizException.of(GlobalErrorCode.BAD_REQUEST, "锁定量不足，无法解锁"), n.negate());
    }

    /** 结算出库（核销锁定）：quantity -= n 且 lockedQty -= n，前提 lockedQty ≥ n。 */
    @Transactional(rollbackFor = Exception.class)
    public void outbound(Long skuId, Long warehouseId, BigDecimal n, String bizNo, String idemKey) {
        requirePositive(n);
        requireGoodsSku(skuId);
        execute(skuId, warehouseId, n, bizNo, idemKey, GoodsConstants.ACTION_OUTBOUND, false,
                (id, tenant) -> stockRepository.outboundFromLock(id, tenant, n),
                () -> BizException.of(GlobalErrorCode.BAD_REQUEST, "锁定量不足，无法结算出库"), n.negate());
    }

    /** 手动发货（无锁定）：quantity -= n，前提可用量 ≥ n。 */
    @Transactional(rollbackFor = Exception.class)
    public void outboundDirect(Long skuId, Long warehouseId, BigDecimal n, String bizNo, String idemKey) {
        requirePositive(n);
        requireGoodsSku(skuId);
        execute(skuId, warehouseId, n, bizNo, idemKey, GoodsConstants.ACTION_OUTBOUND, false,
                (id, tenant) -> stockRepository.outboundDirect(id, tenant, n),
                () -> BizException.of(GlobalErrorCode.BAD_REQUEST, "库存不足，无法发货"), n.negate());
    }

    /** 退货还原：quantity += n，lockedQty 不变。 */
    @Transactional(rollbackFor = Exception.class)
    public void restore(Long skuId, Long warehouseId, BigDecimal n, String bizNo, String idemKey) {
        requirePositive(n);
        requireGoodsSku(skuId);
        execute(skuId, warehouseId, n, bizNo, idemKey, GoodsConstants.ACTION_RESTORE, false,
                (id, tenant) -> stockRepository.restore(id, tenant, n));
    }

    /** 损益调整：delta 可正可负，负向需可用量 ≥ |delta|。 */
    @Transactional(rollbackFor = Exception.class)
    public void adjust(Long skuId, Long warehouseId, BigDecimal delta, String bizNo, String idemKey) {
        if (delta == null || delta.compareTo(BigDecimal.ZERO) == 0) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "调整量不能为 0");
        }
        requireGoodsSku(skuId);
        execute(skuId, warehouseId, delta.abs(), bizNo, idemKey, GoodsConstants.ACTION_ADJUST, false,
                (id, tenant) -> stockRepository.adjust(id, tenant, delta),
                () -> BizException.of(GlobalErrorCode.BAD_REQUEST, "可用库存不足，无法调减"), delta);
    }

    /** 批量核销出库：按 skuId 排序后逐个执行，固定加锁顺序防死锁；整批一个事务，任一失败全回滚。 */
    @Transactional(rollbackFor = Exception.class)
    public void outboundBatch(List<OutboundItem> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        List<OutboundItem> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparing(OutboundItem::getSkuId));
        for (OutboundItem item : sorted) {
            outbound(item.getSkuId(), item.getWarehouseId(), item.getQuantity(), item.getBizNo(), item.getIdemKey());
        }
    }

    /** 批量出库项。 */
    public static class OutboundItem {
        private final Long skuId;
        private final Long warehouseId;
        private final BigDecimal quantity;
        private final String bizNo;
        private final String idemKey;

        public OutboundItem(Long skuId, Long warehouseId, BigDecimal quantity, String bizNo, String idemKey) {
            this.skuId = skuId;
            this.warehouseId = warehouseId;
            this.quantity = quantity;
            this.bizNo = bizNo;
            this.idemKey = idemKey;
        }

        public Long getSkuId() { return skuId; }
        public Long getWarehouseId() { return warehouseId; }
        public BigDecimal getQuantity() { return quantity; }
        public String getBizNo() { return bizNo; }
        public String getIdemKey() { return idemKey; }
    }

    // ==================== 统一编排 ====================

    @FunctionalInterface
    private interface StockUpdate {
        int apply(Long id, String tenantId);
    }

    /** 默认成功、回滚时用 CONFLICT 的守卫异常。 */
    private void execute(Long skuId, Long warehouseId, BigDecimal absN, String bizNo, String idemKey,
                         String action, boolean createIfMissing, StockUpdate updater) {
        execute(skuId, warehouseId, absN, bizNo, idemKey, action, createIfMissing, updater,
                () -> BizException.of(GlobalErrorCode.CONFLICT, "库存操作未满足条件"), absN);
    }

    /**
     * 一次库存操作的统一编排：
     * 1. 幂等预检（命中直接返回）→ 2. 查/建库存 → 3. 条件更新（守卫写在 where）→ 4. 记流水带快照。
     * 更新与记账同事务：更新抛异常则流水不落；更新成功才追加流水。
     *
     * @param absN         操作量的绝对值（用于合法性校验）
     * @param changeSigned 写入流水的带符号变动量
     */
    private void execute(Long skuId, Long warehouseId, BigDecimal absN, String bizNo, String idemKey,
                         String action, boolean createIfMissing, StockUpdate updater,
                         Supplier<BizException> onGuardFail, BigDecimal changeSigned) {
        String tenantId = LoginContext.currentTenantId();

        // 1. 幂等快路径
        if (idemKey != null && !idemKey.isEmpty() && flowRepository.findByIdemKey(idemKey)
                .filter(f -> tenantId.equals(f.getTenantId())).isPresent()) {
            return;
        }

        // 2. 查/建库存
        Stock stock = requireStock(skuId, warehouseId, tenantId, createIfMissing);
        Long stockId = stock.getId();

        // 3. 条件更新（clearAutomatically 清上下文；守卫不满足影响行数 0）
        int rows = updater.apply(stockId, tenantId);
        if (rows == 0) {
            throw onGuardFail.get();
        }

        // 4. 记流水，带变动后快照
        Stock latest = stockRepository.findById(stockId)
                .orElseThrow(() -> BizException.of(GlobalErrorCode.SYSTEM_ERROR, "库存记录丢失"));
        StockFlow flow = new StockFlow();
        flow.setSkuId(skuId);
        flow.setWarehouseId(warehouseId);
        flow.setAction(action);
        flow.setChangeQty(changeSigned);
        flow.setAfterQuantity(latest.getQuantity());
        flow.setAfterLockedQty(latest.getLockedQty());
        flow.setBizNo(bizNo);
        flow.setIdemKey(idemKey);
        flow.setTenantId(tenantId);
        flowRepository.save(flow);
    }

    // ==================== 内部 ====================

    private Stock requireStock(Long skuId, Long warehouseId, String tenantId, boolean createIfMissing) {
        Stock stock = stockRepository.findBySkuIdAndWarehouseId(skuId, warehouseId).orElse(null);
        if (stock != null) {
            return stock;
        }
        if (!createIfMissing) {
            throw BizException.of(GlobalErrorCode.NOT_FOUND, "库存记录不存在，请先入库");
        }
        Stock created = new Stock();
        created.setSkuId(skuId);
        created.setWarehouseId(warehouseId);
        created.setTenantId(tenantId);
        created.setQuantity(BigDecimal.ZERO);
        created.setLockedQty(BigDecimal.ZERO);
        // 立即 flush：后续条件更新 clearAutomatically 会清上下文，确保数据库已有此行
        return stockRepository.saveAndFlush(created);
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
        if (n == null || n.compareTo(BigDecimal.ZERO) <= 0) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "数量必须大于 0");
        }
    }
}
