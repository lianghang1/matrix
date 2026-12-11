package com.sfi.matrix.app.goods;

import com.sfi.matrix.app.goods.constant.GoodsConstants;
import com.sfi.matrix.app.goods.entity.Goods;
import com.sfi.matrix.app.goods.entity.Sku;
import com.sfi.matrix.app.goods.entity.Stock;
import com.sfi.matrix.app.goods.entity.StockFlow;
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
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 库存服务核心测试：锁定/结算出库/解锁/还原/损益/幂等/不变量/服务拦截。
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
    }

    private static final String TENANT = "T-GOODS-TEST";

    @Autowired StockService stockService;
    @Autowired GoodsRepository goodsRepository;
    @Autowired SkuRepository skuRepository;
    @Autowired StockRepository stockRepository;
    @Autowired StockFlowRepository flowRepository;

    private Long goodsId;
    private Long serviceGoodsId;
    private Long skuId;
    private Long serviceSkuId;
    private final Long warehouseId = 1001L;

    @BeforeEach
    void setUp() {
        LoginUser user = new LoginUser();
        user.setAccountId(1L);
        user.setTenantId(TENANT);
        LoginContext.set(user);

        flowRepository.deleteAll();
        stockRepository.deleteAll();
        skuRepository.deleteAll();
        goodsRepository.deleteAll();

        Goods goods = new Goods();
        goods.setTenantId(TENANT);
        goods.setGoodsCode("G-001");
        goods.setGoodsName("测试商品");
        goods.setGoodsType(GoodsConstants.GOODS_TYPE_GOODS);
        goodsId = goodsRepository.save(goods).getId();

        Sku sku = new Sku();
        sku.setTenantId(TENANT);
        sku.setGoodsId(goodsId);
        sku.setSkuCode("SKU-001");
        sku.setPrice(new BigDecimal("10.00"));
        skuId = skuRepository.save(sku).getId();

        Goods service = new Goods();
        service.setTenantId(TENANT);
        service.setGoodsCode("S-001");
        service.setGoodsName("测试服务");
        service.setGoodsType(GoodsConstants.GOODS_TYPE_SERVICE);
        serviceGoodsId = goodsRepository.save(service).getId();

        Sku serviceSku = new Sku();
        serviceSku.setTenantId(TENANT);
        serviceSku.setGoodsId(serviceGoodsId);
        serviceSku.setSkuCode("SKU-S-001");
        serviceSkuId = skuRepository.save(serviceSku).getId();
    }

    @AfterEach
    void tearDown() {
        LoginContext.clear();
    }

    private Stock stock() {
        return stockRepository.findBySkuIdAndWarehouseId(skuId, warehouseId)
                .orElseThrow(() -> new AssertionError("库存记录不存在"));
    }

    @Test
    @Order(1)
    void 入库后可售量等于在库量() {
        stockService.inbound(skuId, warehouseId, new BigDecimal("10"), "IN-001", "IN-001:in");
        Stock s = stock();
        assertEquals(0, new BigDecimal("10").compareTo(s.getQuantity()));
        assertEquals(0, new BigDecimal("0").compareTo(s.getLockedQty()));
        assertEquals(1, flowRepository.findByBizNoOrderByCreateTimeAsc("IN-001").size());
    }

    @Test
    @Order(2)
    void 锁定减少可售量但不在库() {
        stockService.inbound(skuId, warehouseId, new BigDecimal("10"), "IN-002", "IN-002:in");
        stockService.lock(skuId, warehouseId, new BigDecimal("3"), "ORD-002", "ORD-002:lock");
        Stock s = stock();
        assertEquals(0, new BigDecimal("10").compareTo(s.getQuantity()));
        assertEquals(0, new BigDecimal("3").compareTo(s.getLockedQty()));
        assertEquals(0, new BigDecimal("7").compareTo(s.getQuantity().subtract(s.getLockedQty())));
    }

    @Test
    @Order(3)
    void 锁定超可用量被拒绝() {
        stockService.inbound(skuId, warehouseId, new BigDecimal("5"), "IN-003", "IN-003:in");
        assertThrows(BizException.class, () ->
                stockService.lock(skuId, warehouseId, new BigDecimal("6"), "ORD-003", "ORD-003:lock"));
        assertEquals(0, new BigDecimal("0").compareTo(stock().getLockedQty()));
    }

    @Test
    @Order(4)
    void 结算出库后可售量不变() {
        stockService.inbound(skuId, warehouseId, new BigDecimal("10"), "IN-004", "IN-004:in");
        stockService.lock(skuId, warehouseId, new BigDecimal("3"), "ORD-004", "ORD-004:lock");
        stockService.outbound(skuId, warehouseId, new BigDecimal("3"), "ORD-004", "ORD-004:out");
        Stock s = stock();
        assertEquals(0, new BigDecimal("7").compareTo(s.getQuantity()));
        assertEquals(0, new BigDecimal("0").compareTo(s.getLockedQty()));
        assertEquals(0, new BigDecimal("7").compareTo(s.getQuantity().subtract(s.getLockedQty())));
    }

    @Test
    @Order(5)
    void 未发货取消解锁归还可售() {
        stockService.inbound(skuId, warehouseId, new BigDecimal("10"), "IN-005", "IN-005:in");
        stockService.lock(skuId, warehouseId, new BigDecimal("4"), "ORD-005", "ORD-005:lock");
        stockService.unlock(skuId, warehouseId, new BigDecimal("4"), "ORD-005", "ORD-005:unlock");
        Stock s = stock();
        assertEquals(0, new BigDecimal("10").compareTo(s.getQuantity()));
        assertEquals(0, new BigDecimal("0").compareTo(s.getLockedQty()));
    }

    @Test
    @Order(6)
    void 退货还原增加在库() {
        stockService.inbound(skuId, warehouseId, new BigDecimal("10"), "IN-006", "IN-006:in");
        stockService.lock(skuId, warehouseId, new BigDecimal("2"), "ORD-006", "ORD-006:lock");
        stockService.outbound(skuId, warehouseId, new BigDecimal("2"), "ORD-006", "ORD-006:out");
        stockService.restore(skuId, warehouseId, new BigDecimal("2"), "ORD-006", "ORD-006:restore");
        Stock s = stock();
        assertEquals(0, new BigDecimal("10").compareTo(s.getQuantity()));
        assertEquals(0, new BigDecimal("0").compareTo(s.getLockedQty()));
    }

    @Test
    @Order(7)
    void 重复幂等键不重复加减库存() {
        stockService.inbound(skuId, warehouseId, new BigDecimal("10"), "IN-007", "IN-007:in");
        stockService.lock(skuId, warehouseId, new BigDecimal("3"), "ORD-007", "ORD-007:lock");
        stockService.lock(skuId, warehouseId, new BigDecimal("3"), "ORD-007", "ORD-007:lock");
        Stock s = stock();
        assertEquals(0, new BigDecimal("3").compareTo(s.getLockedQty()));
        long lockFlows = flowRepository.findByBizNoOrderByCreateTimeAsc("ORD-007").stream()
                .filter(f -> GoodsConstants.ACTION_LOCK.equals(f.getAction())).count();
        assertEquals(1, lockFlows);
    }

    @Test
    @Order(8)
    void 服务类SKU拒绝库存操作() {
        assertThrows(BizException.class, () ->
                stockService.inbound(serviceSkuId, warehouseId, new BigDecimal("1"), "SIN-008", "SIN-008:in"));
    }

    @Test
    @Order(9)
    void 手动发货走可用量不受锁定影响() {
        stockService.inbound(skuId, warehouseId, new BigDecimal("10"), "IN-009", "IN-009:in");
        stockService.lock(skuId, warehouseId, new BigDecimal("6"), "ORD-009", "ORD-009:lock");
        stockService.outboundDirect(skuId, warehouseId, new BigDecimal("4"), "Ship-009", "Ship-009:out");
        Stock s = stock();
        assertEquals(0, new BigDecimal("6").compareTo(s.getQuantity()));
        assertEquals(0, new BigDecimal("6").compareTo(s.getLockedQty()));
        assertEquals(0, new BigDecimal("0").compareTo(s.getQuantity().subtract(s.getLockedQty())));
    }

    @Test
    @Order(10)
    void 损益调减超可用量被拒绝() {
        stockService.inbound(skuId, warehouseId, new BigDecimal("5"), "IN-010", "IN-010:in");
        stockService.lock(skuId, warehouseId, new BigDecimal("4"), "ORD-010", "ORD-010:lock");
        assertThrows(BizException.class, () ->
                stockService.adjust(skuId, warehouseId, new BigDecimal("-2"), "ADJ-010", "ADJ-010:adjust"));
        assertEquals(0, new BigDecimal("5").compareTo(stock().getQuantity()));
    }
}
