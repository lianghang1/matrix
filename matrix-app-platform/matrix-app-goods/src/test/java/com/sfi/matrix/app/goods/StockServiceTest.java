package com.sfi.matrix.app.goods;

import com.sfi.matrix.app.goods.constant.GoodsConstants;
import com.sfi.matrix.app.goods.entity.Goods;
import com.sfi.matrix.app.goods.entity.Sku;
import com.sfi.matrix.app.goods.entity.Stock;
import com.sfi.matrix.app.goods.entity.StockFlow;
import com.sfi.matrix.app.goods.entity.StockReservation;
import com.sfi.matrix.app.goods.repository.*;
import com.sfi.matrix.app.goods.service.StockService;
import com.sfi.matrix.boot.core.exception.BizException;
import com.sfi.matrix.boot.core.identity.LoginContext;
import com.sfi.matrix.boot.core.identity.LoginUser;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 库存服务测试：状态机、两域隔离、归属、差额、退款还原、撤销核销、进销存单据、并发串行化、服务拦截。
 *
 * @author lianghang
 */
@SpringBootTest
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class StockServiceTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @ComponentScan(basePackages = "com.sfi.matrix.app.goods",
            excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE,
                    classes = com.sfi.matrix.app.goods.config.GoodsMenuInitializer.class))
    @EntityScan(basePackages = "com.sfi.matrix.app.goods")
    @EnableJpaRepositories(basePackages = "com.sfi.matrix.app.goods")
    static class TestApp {
        @Bean
        com.sfi.matrix.app.support.service.file.FileService fileService() {
            return org.mockito.Mockito.mock(com.sfi.matrix.app.support.service.file.FileService.class);
        }
    }

    private static final String TENANT = "T-GOODS-TEST";

    @Autowired StockService stockService;
    @Autowired GoodsRepository goodsRepository;
    @Autowired SkuRepository skuRepository;
    @Autowired StockRepository stockRepository;
    @Autowired StockFlowRepository flowRepository;
    @Autowired StockReservationRepository reservationRepository;

    private Long goodsId;
    private Long serviceSkuId;
    private Long skuId;
    private final Long warehouseId = 1001L;
    private final Long warehouse2Id = 1002L;

    @BeforeEach
    void setUp() {
        LoginUser user = new LoginUser();
        user.setAccountId(1L);
        user.setTenantId(TENANT);
        LoginContext.set(user);

        flowRepository.deleteAll();
        reservationRepository.deleteAll();
        stockRepository.deleteAll();
        skuRepository.deleteAll();
        goodsRepository.deleteAll();

        Goods goods = new Goods();
        goods.setTenantId(TENANT);
        goods.setGoodsCode("G-001");
        goods.setGoodsName("测试商品");
        goods.setGoodsType(GoodsConstants.GOODS_TYPE_GOODS);
        goodsId = goodsRepository.save(goods).getId();
        skuId = skuRepository.save(sku(goodsId, "SKU-001")).getId();

        Goods service = new Goods();
        service.setTenantId(TENANT);
        service.setGoodsCode("S-001");
        service.setGoodsName("测试服务");
        service.setGoodsType(GoodsConstants.GOODS_TYPE_SERVICE);
        Long serviceGoodsId = goodsRepository.save(service).getId();
        serviceSkuId = skuRepository.save(sku(serviceGoodsId, "SKU-S-001")).getId();
    }

    private Sku sku(Long goodsId, String code) {
        Sku s = new Sku();
        s.setTenantId(TENANT);
        s.setGoodsId(goodsId);
        s.setSkuCode(code);
        s.setPrice(new BigDecimal("10.00"));
        return s;
    }

    @AfterEach
    void tearDown() {
        LoginContext.clear();
    }

    private Stock stock() {
        return stockRepository.findBySkuIdAndWarehouseId(skuId, warehouseId)
                .orElseThrow(() -> new AssertionError("库存记录不存在"));
    }

    private Stock stock(Long wh) {
        return stockRepository.findBySkuIdAndWarehouseId(skuId, wh)
                .orElseThrow(() -> new AssertionError("库存记录不存在"));
    }

    private Optional<StockReservation> reservation(String orderNo) {
        return reservationRepository.findByTenantIdAndOrderNoAndSkuId(TENANT, orderNo, skuId);
    }

    private void inbound(String qty) {
        stockService.inbound("IN-BASE-" + qty, skuId, warehouseId, new BigDecimal(qty));
    }

    // ==================== 进销存域 ====================

    @Test
    @Order(1)
    void 入库后可售量等于在库量() {
        inbound("10");
        Stock s = stock();
        eq("10", s.getQuantity());
        eq("0", s.getLockedQty());
        assertEquals(1, flowRepository.findByBizDomainAndBizNoOrderByCreateTimeAsc(
                GoodsConstants.BIZ_DOMAIN_INV, "IN-BASE-10").size());
    }

    @Test
    @Order(2)
    void 出库单只扣可售量不碰锁定() {
        inbound("10");
        stockService.reserve("ORD-OUT", skuId, warehouseId, new BigDecimal("6"));
        stockService.outbound("OUT-001", skuId, warehouseId, new BigDecimal("3"));
        Stock s = stock();
        eq("7", s.getQuantity());
        eq("6", s.getLockedQty());
    }

    @Test
    @Order(3)
    void 出库单超可售量被拒绝() {
        inbound("10");
        stockService.reserve("ORD-OUT2", skuId, warehouseId, new BigDecimal("8"));
        assertThrows(BizException.class, () ->
                stockService.outbound("OUT-002", skuId, warehouseId, new BigDecimal("3")));
        eq("10", stock().getQuantity());
    }

    @Test
    @Order(4)
    void 调拨源仓出目标仓入() {
        inbound("10");
        stockService.transfer("TR-001", skuId, warehouseId, warehouse2Id, new BigDecimal("4"));
        eq("6", stock().getQuantity());
        eq("4", stock(warehouse2Id).getQuantity());
        List<StockFlow> flows = flowRepository.findByBizDomainAndBizNoOrderByCreateTimeAsc(
                GoodsConstants.BIZ_DOMAIN_INV, "TR-001");
        assertEquals(2, flows.size());
    }

    @Test
    @Order(5)
    void 盘点调整在库量() {
        inbound("10");
        stockService.check("PD-001", skuId, warehouseId, new BigDecimal("8"));
        eq("8", stock().getQuantity());
    }

    @Test
    @Order(6)
    void 盘点不得低于已锁定量() {
        inbound("10");
        stockService.reserve("ORD-PD", skuId, warehouseId, new BigDecimal("6"));
        assertThrows(BizException.class, () ->
                stockService.check("PD-002", skuId, warehouseId, new BigDecimal("4")));
        eq("10", stock().getQuantity());
    }

    @Test
    @Order(7)
    void 进销存单据重复提交幂等() {
        inbound("10");
        stockService.outbound("OUT-003", skuId, warehouseId, new BigDecimal("3"));
        stockService.outbound("OUT-003", skuId, warehouseId, new BigDecimal("3"));
        eq("7", stock().getQuantity());
    }

    // ==================== 订单域：状态机 ====================

    @Test
    @Order(8)
    void 锁定减少可售量但不在库() {
        inbound("10");
        stockService.reserve("ORD-1", skuId, warehouseId, new BigDecimal("3"));
        eq("10", stock().getQuantity());
        eq("3", stock().getLockedQty());
        eq("3", reservation("ORD-1").get().getQuantity());
        assertEquals(GoodsConstants.RESERVE_PENDING, reservation("ORD-1").get().getStatus());
    }

    @Test
    @Order(9)
    void 锁定超可用量被拒绝() {
        inbound("5");
        assertThrows(BizException.class, () ->
                stockService.reserve("ORD-2", skuId, warehouseId, new BigDecimal("6")));
        eq("0", stock().getLockedQty());
        assertFalse(reservation("ORD-2").isPresent());
    }

    @Test
    @Order(10)
    void 设定目标值多次改动取最终值() {
        inbound("10");
        stockService.reserve("ORD-3", skuId, warehouseId, new BigDecimal("3"));
        stockService.reserve("ORD-3", skuId, warehouseId, new BigDecimal("1"));
        eq("1", stock().getLockedQty());
        stockService.reserve("ORD-3", skuId, warehouseId, new BigDecimal("5"));
        eq("5", stock().getLockedQty());
        stockService.reserve("ORD-3", skuId, warehouseId, new BigDecimal("5"));
        eq("5", stock().getLockedQty());
    }

    @Test
    @Order(11)
    void 核销可售量不变且转已核销() {
        inbound("10");
        stockService.reserve("ORD-4", skuId, warehouseId, new BigDecimal("3"));
        stockService.confirm("ORD-4", skuId);
        eq("7", stock().getQuantity());
        eq("0", stock().getLockedQty());
        assertEquals(GoodsConstants.RESERVE_CONFIRMED, reservation("ORD-4").get().getStatus());
    }

    @Test
    @Order(12)
    void 取消归还可售并转已取消() {
        inbound("10");
        stockService.reserve("ORD-5", skuId, warehouseId, new BigDecimal("4"));
        stockService.cancel("ORD-5", skuId);
        eq("10", stock().getQuantity());
        eq("0", stock().getLockedQty());
        assertEquals(GoodsConstants.RESERVE_CANCELLED, reservation("ORD-5").get().getStatus());
    }

    @Test
    @Order(13)
    void 退款还原货回原仓并转已退款() {
        inbound("10");
        stockService.reserve("ORD-6", skuId, warehouseId, new BigDecimal("3"));
        stockService.confirm("ORD-6", skuId);
        eq("7", stock().getQuantity());
        stockService.refund("ORD-6", skuId);
        eq("10", stock().getQuantity());
        eq("0", stock().getLockedQty());
        assertEquals(GoodsConstants.RESERVE_REFUNDED, reservation("ORD-6").get().getStatus());
        // 退款流水记在订单域、原仓库
        List<StockFlow> refunds = flowRepository.findByBizDomainAndBizNoOrderByCreateTimeAsc(
                GoodsConstants.BIZ_DOMAIN_ORDER, "ORD-6");
        assertTrue(refunds.stream().anyMatch(f -> GoodsConstants.ACTION_REFUND.equals(f.getAction())
                && warehouseId.equals(f.getWarehouseId())));
    }

    @Test
    @Order(14)
    void 不同订单锁定互不挪用() {
        inbound("10");
        stockService.reserve("A", skuId, warehouseId, new BigDecimal("3"));
        stockService.reserve("B", skuId, warehouseId, new BigDecimal("2"));
        eq("5", stock().getLockedQty());
        stockService.confirm("A", skuId);
        eq("7", stock().getQuantity());
        eq("2", stock().getLockedQty());
        eq("2", reservation("B").get().getQuantity());
        stockService.confirm("B", skuId);
        eq("5", stock().getQuantity());
        eq("0", stock().getLockedQty());
    }

    @Test
    @Order(15)
    void 终态重复调用幂等() {
        inbound("10");
        stockService.reserve("ORD-7", skuId, warehouseId, new BigDecimal("3"));
        stockService.confirm("ORD-7", skuId);
        stockService.confirm("ORD-7", skuId);
        eq("7", stock().getQuantity());
        stockService.reserve("ORD-7B", skuId, warehouseId, new BigDecimal("2"));
        stockService.cancel("ORD-7B", skuId);
        stockService.cancel("ORD-7B", skuId);
        eq("7", stock().getQuantity());
        eq("0", stock().getLockedQty());
    }

    @Test
    @Order(16)
    void 未锁定直接核销取消退款均报错() {
        inbound("10");
        assertThrows(BizException.class, () -> stockService.confirm("NO-SUCH", skuId));
        assertThrows(BizException.class, () -> stockService.cancel("NO-SUCH", skuId));
        assertThrows(BizException.class, () -> stockService.refund("NO-SUCH", skuId));
    }

    @Test
    @Order(17)
    void 乱序操作报错() {
        inbound("10");
        // 待核销不能直接退款
        stockService.reserve("ORD-8", skuId, warehouseId, new BigDecimal("3"));
        assertThrows(BizException.class, () -> stockService.refund("ORD-8", skuId));
        // 已核销不能取消/改量
        stockService.confirm("ORD-8", skuId);
        assertThrows(BizException.class, () -> stockService.cancel("ORD-8", skuId));
        assertThrows(BizException.class, () ->
                stockService.reserve("ORD-8", skuId, warehouseId, new BigDecimal("5")));
        // 已取消不能核销
        stockService.reserve("ORD-8B", skuId, warehouseId, new BigDecimal("2"));
        stockService.cancel("ORD-8B", skuId);
        assertThrows(BizException.class, () -> stockService.confirm("ORD-8B", skuId));
    }

    @Test
    @Order(18)
    void 同一单号两域互不污染() {
        inbound("10");
        // 订单域：订单号 "SAME" 锁定 3
        stockService.reserve("SAME", skuId, warehouseId, new BigDecimal("3"));
        eq("3", reservation("SAME").get().getQuantity());
        // 进销存域：单据号同为 "SAME" 的入库单，不写预占单
        stockService.inbound("SAME", skuId, warehouseId, new BigDecimal("5"));
        eq("3", reservation("SAME").get().getQuantity());
        eq("15", stock().getQuantity());
        // 两域流水按域分开
        assertEquals(1, flowRepository.findByBizDomainAndBizNoOrderByCreateTimeAsc(
                GoodsConstants.BIZ_DOMAIN_INV, "SAME").size());
        assertTrue(flowRepository.findByBizDomainAndBizNoOrderByCreateTimeAsc(
                GoodsConstants.BIZ_DOMAIN_ORDER, "SAME").size() >= 1);
    }

    @Test
    @Order(19)
    void 批量核销按订单各自数量() {
        inbound("20");
        stockService.reserve("BA", skuId, warehouseId, new BigDecimal("3"));
        stockService.reserve("BB", skuId, warehouseId, new BigDecimal("4"));
        List<StockService.ConfirmItem> items = new java.util.ArrayList<>();
        items.add(new StockService.ConfirmItem("BA", skuId));
        items.add(new StockService.ConfirmItem("BB", skuId));
        stockService.confirmBatch(items);
        eq("13", stock().getQuantity());
        eq("0", stock().getLockedQty());
    }

    @Test
    @Order(20)
    void 服务类SKU拒绝库存操作() {
        assertThrows(BizException.class, () ->
                stockService.inbound("SIN", serviceSkuId, warehouseId, new BigDecimal("1")));
        assertThrows(BizException.class, () ->
                stockService.reserve("SORD", serviceSkuId, warehouseId, new BigDecimal("1")));
    }

    @Test
    @Order(21)
    void 并发锁定同一单同一SKU结果正确() throws Exception {
        BigDecimal base = new BigDecimal("10");
        stockService.inbound("IN-CONC", skuId, warehouseId, base);
        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicReference<Throwable> error = new AtomicReference<>();
        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                // 并发线程各自设置登录上下文
                LoginUser user = new LoginUser();
                user.setAccountId(1L);
                user.setTenantId(TENANT);
                LoginContext.set(user);
                try {
                    start.await();
                    stockService.reserve("CONC-ORD", skuId, warehouseId, new BigDecimal("3"));
                } catch (Throwable t) {
                    error.compareAndSet(null, t);
                } finally {
                    LoginContext.clear();
                    done.countDown();
                }
            });
        }
        start.countDown();
        assertTrue(done.await(30, TimeUnit.SECONDS), "并发任务超时");
        pool.shutdown();
        assertNull(error.get(), "并发锁定出现异常: " + error.get());
        // 目标值语义：8 次并发都设 3，最终锁定只能是 3，不能累加成 24
        eq("3", stock().getLockedQty());
        eq("3", reservation("CONC-ORD").get().getQuantity());
    }

    // ==================== 撤销核销：退回未付款 ====================

    @Test
    @Order(22)
    void 撤销核销实物回仓并重新锁定可售不变() {
        inbound("10");
        stockService.reserve("ORD-U1", skuId, warehouseId, new BigDecimal("3"));
        stockService.confirm("ORD-U1", skuId);
        eq("7", stock().getQuantity());
        eq("0", stock().getLockedQty());
        stockService.unconfirm("ORD-U1", skuId);
        // 回仓 +3 且重新锁定 +3，可售量仍是 7
        eq("10", stock().getQuantity());
        eq("3", stock().getLockedQty());
        assertEquals(GoodsConstants.RESERVE_UNCONFIRMED, reservation("ORD-U1").get().getStatus());
        eq("3", reservation("ORD-U1").get().getQuantity());
        // 撤销核销流水记在订单域原仓库
        List<StockFlow> flows = flowRepository.findByBizDomainAndBizNoOrderByCreateTimeAsc(
                GoodsConstants.BIZ_DOMAIN_ORDER, "ORD-U1");
        assertTrue(flows.stream().anyMatch(f -> GoodsConstants.ACTION_UNCONFIRM.equals(f.getAction())
                && warehouseId.equals(f.getWarehouseId())));
    }

    @Test
    @Order(23)
    void 撤销核销后可再次核销即重新支付() {
        inbound("10");
        stockService.reserve("ORD-U2", skuId, warehouseId, new BigDecimal("4"));
        stockService.confirm("ORD-U2", skuId);
        stockService.unconfirm("ORD-U2", skuId);
        eq("10", stock().getQuantity());
        eq("4", stock().getLockedQty());
        // 未付款状态改数量
        stockService.reserve("ORD-U2", skuId, warehouseId, new BigDecimal("5"));
        eq("5", stock().getLockedQty());
        // 重新支付核销
        stockService.confirm("ORD-U2", skuId);
        eq("5", stock().getQuantity());
        eq("0", stock().getLockedQty());
        assertEquals(GoodsConstants.RESERVE_CONFIRMED, reservation("ORD-U2").get().getStatus());
    }

    @Test
    @Order(24)
    void 重复撤销核销幂等() {
        inbound("10");
        stockService.reserve("ORD-U3", skuId, warehouseId, new BigDecimal("3"));
        stockService.confirm("ORD-U3", skuId);
        stockService.unconfirm("ORD-U3", skuId);
        stockService.unconfirm("ORD-U3", skuId);
        eq("10", stock().getQuantity());
        eq("3", stock().getLockedQty());
        assertEquals(1, flowRepository.findByBizDomainAndBizNoOrderByCreateTimeAsc(
                GoodsConstants.BIZ_DOMAIN_ORDER, "ORD-U3").stream()
                .filter(f -> GoodsConstants.ACTION_UNCONFIRM.equals(f.getAction())).count());
    }

    @Test
    @Order(25)
    void 撤销核销后取消订单释放锁定() {
        inbound("10");
        stockService.reserve("ORD-U4", skuId, warehouseId, new BigDecimal("3"));
        stockService.confirm("ORD-U4", skuId);
        stockService.unconfirm("ORD-U4", skuId);
        stockService.cancel("ORD-U4", skuId);
        eq("10", stock().getQuantity());
        eq("0", stock().getLockedQty());
        assertEquals(GoodsConstants.RESERVE_CANCELLED, reservation("ORD-U4").get().getStatus());
    }

    @Test
    @Order(26)
    void 撤销核销乱序报错且与退款语义区分() {
        inbound("10");
        // 未核销不能撤销核销
        stockService.reserve("ORD-U5", skuId, warehouseId, new BigDecimal("3"));
        assertThrows(BizException.class, () -> stockService.unconfirm("ORD-U5", skuId));
        // 不存在的单不能撤销核销
        assertThrows(BizException.class, () -> stockService.unconfirm("NO-SUCH", skuId));
        // 真退款（订单关闭、货变可售）后不能再撤销核销
        stockService.confirm("ORD-U5", skuId);
        stockService.refund("ORD-U5", skuId);
        assertThrows(BizException.class, () -> stockService.unconfirm("ORD-U5", skuId));
        eq("10", stock().getQuantity());
        eq("0", stock().getLockedQty());
    }

    private void eq(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                "期望 " + expected + "，实际 " + actual);
    }
}
