package com.sfi.matrix.app.goods;

import com.sfi.matrix.app.goods.constant.GoodsConstants;
import com.sfi.matrix.app.goods.dto.GoodsAggregateSaveDto;
import com.sfi.matrix.app.goods.dto.GoodsAttrSaveDto;
import com.sfi.matrix.app.goods.dto.GoodsDetailVO;
import com.sfi.matrix.app.goods.dto.GoodsSpecSaveDto;
import com.sfi.matrix.app.goods.dto.SkuSaveDto;
import com.sfi.matrix.app.goods.dto.content.ImageContent;
import com.sfi.matrix.app.goods.dto.GoodsBlockSaveDto;
import com.sfi.matrix.app.goods.entity.Goods;
import com.sfi.matrix.app.goods.entity.GoodsAttr;
import com.sfi.matrix.app.goods.entity.GoodsBlock;
import com.sfi.matrix.app.goods.entity.GoodsSpec;
import com.sfi.matrix.app.goods.entity.Sku;
import com.sfi.matrix.app.goods.repository.GoodsAttrRepository;
import com.sfi.matrix.app.goods.repository.GoodsBlockRepository;
import com.sfi.matrix.app.goods.repository.GoodsRepository;
import com.sfi.matrix.app.goods.repository.GoodsSpecRepository;
import com.sfi.matrix.app.goods.repository.SkuRepository;
import com.sfi.matrix.app.goods.service.GoodsService;
import com.sfi.matrix.app.support.dto.FileDTO;
import com.sfi.matrix.app.support.service.file.FileService;
import com.sfi.matrix.boot.core.identity.LoginContext;
import com.sfi.matrix.boot.core.identity.LoginUser;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import javax.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * 商品聚合测试：单请求编排子表、SKU diff 软删、子表全量替换、详情装配、租户隔离。
 *
 * @author lianghang
 */
@SpringBootTest(classes = StockServiceTest.TestApp.class,
        properties = "spring.datasource.url=jdbc:h2:mem:goods-aggregate;DB_CLOSE_DELAY=-1;MODE=MySQL")
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class GoodsAggregateTest {

    private static final String TENANT = "T-AGG-TEST";

    @Autowired GoodsService goodsService;
    @Autowired GoodsRepository goodsRepository;
    @Autowired GoodsSpecRepository specRepository;
    @Autowired GoodsAttrRepository attrRepository;
    @Autowired SkuRepository skuRepository;
    @Autowired GoodsBlockRepository blockRepository;
    @Autowired EntityManager entityManager;
    @MockBean FileService fileService;

    @BeforeEach
    void setUp() {
        LoginUser user = new LoginUser();
        user.setAccountId(1L);
        user.setTenantId(TENANT);
        LoginContext.set(user);

        blockRepository.deleteAll();
        skuRepository.deleteAll();
        attrRepository.deleteAll();
        specRepository.deleteAll();
        goodsRepository.deleteAll();

        FileDTO file = new FileDTO();
        file.setId(1001L);
        file.setUrl("https://cdn.example.com/f/1001");
        file.setThumbUrl("https://cdn.example.com/f/1001?t=1");
        when(fileService.get(1001L)).thenReturn(file);
    }

    @AfterEach
    void tearDown() {
        LoginContext.clear();
    }

    private GoodsSpecSaveDto spec(String name, String value) {
        GoodsSpecSaveDto s = new GoodsSpecSaveDto();
        s.setSpecName(name);
        s.setSpecValue(value);
        return s;
    }

    private GoodsAttrSaveDto attr(String name, String value) {
        GoodsAttrSaveDto a = new GoodsAttrSaveDto();
        a.setAttrName(name);
        a.setAttrValue(value);
        return a;
    }

    private SkuSaveDto sku(Long id, String code, String specValues) {
        SkuSaveDto s = new SkuSaveDto();
        s.setId(id);
        s.setSkuCode(code);
        s.setSpecValues(specValues);
        s.setPrice(new BigDecimal("10.00"));
        return s;
    }

    private GoodsBlockSaveDto imageBlock(String scene, long fileId) {
        GoodsBlockSaveDto b = new GoodsBlockSaveDto();
        b.setScene(scene);
        b.setType(GoodsConstants.BLOCK_TYPE_IMAGE);
        ImageContent content = new ImageContent();
        content.setFileId(fileId);
        b.setContent(content);
        return b;
    }

    private GoodsAggregateSaveDto dto(String code) {
        GoodsAggregateSaveDto d = new GoodsAggregateSaveDto();
        d.setGoodsCode(code);
        d.setGoodsName("聚合商品");
        d.setCoverFileId(1001L);
        return d;
    }

    @Test
    @Order(1)
    void 一次保存带出全部子表并聚合装配详情() {
        GoodsAggregateSaveDto d = dto("AGG-001");
        d.setSpecs(Arrays.asList(spec("颜色", "红"), spec("颜色", "蓝")));
        d.setAttrs(Collections.singletonList(attr("材质", "实木")));
        d.setSkus(Arrays.asList(sku(null, "SKU-R", "红"), sku(null, "SKU-B", "蓝")));
        d.setBlocks(Arrays.asList(
                imageBlock(GoodsConstants.BLOCK_SCENE_GALLERY, 1001L),
                imageBlock(GoodsConstants.BLOCK_SCENE_DETAIL, 1001L)));

        Goods goods = goodsService.saveAggregate(d);
        assertNotNull(goods.getId());

        GoodsDetailVO vo = goodsService.getDetail(goods.getId());
        assertNotNull(vo.getGoods());
        assertEquals("https://cdn.example.com/f/1001", vo.getCoverUrl());
        assertEquals("https://cdn.example.com/f/1001?t=1", vo.getCoverThumbUrl());
        assertEquals(2, vo.getSpecs().size());
        assertEquals(1, vo.getAttrs().size());
        assertEquals(2, vo.getSkus().size());
        assertEquals(2, vo.getBlocks().size());
        assertNotNull(vo.getSkus().get(0).getSkuCode());
    }

    @Test
    @Order(2)
    void 编辑时SKU按id更新新增未带的软删() {
        GoodsAggregateSaveDto d1 = dto("AGG-002");
        d1.setSkus(Arrays.asList(sku(null, "SKU-A", "红"), sku(null, "SKU-B", "蓝")));
        Goods goods = goodsService.saveAggregate(d1);
        Long goodsId = goods.getId();
        List<Sku> skus = skuRepository.findByGoodsId(goodsId);
        assertEquals(2, skus.size());
        Sku a = skus.stream().filter(s -> "SKU-A".equals(s.getSkuCode())).findFirst().orElseThrow(AssertionError::new);
        Sku b = skus.stream().filter(s -> "SKU-B".equals(s.getSkuCode())).findFirst().orElseThrow(AssertionError::new);

        // 第二次：更新 A（改价）、保留 B 之外新增 C、删除 A/B 中未带的（这里删 B）
        GoodsAggregateSaveDto d2 = new GoodsAggregateSaveDto();
        d2.setId(goodsId);
        d2.setGoodsCode("AGG-002");
        d2.setGoodsName("聚合商品-改");
        SkuSaveDto updateA = sku(a.getId(), "SKU-A", "红");
        updateA.setPrice(new BigDecimal("99.00"));
        d2.setSkus(Arrays.asList(updateA, sku(null, "SKU-C", "绿")));

        goodsService.saveAggregate(d2);

        List<Sku> after = skuRepository.findByGoodsId(goodsId);
        assertEquals(2, after.size(), "软删后未删除的应只剩更新的A与新增的C");
        Sku aAfter = after.stream().filter(s -> s.getId().equals(a.getId())).findFirst().orElseThrow(AssertionError::new);
        assertEquals(0, new BigDecimal("99.00").compareTo(aAfter.getPrice()), "A 的价格应被更新");
        assertTrue(after.stream().anyMatch(s -> "SKU-C".equals(s.getSkuCode())), "C 应新增");
        assertTrue(after.stream().noneMatch(s -> s.getId().equals(b.getId())), "未带的 B 应被软删");
        assertTrue(Boolean.TRUE.equals(rawDeleted("go_sku", b.getId())), "B 应软删而非物理删，deleted=1");
    }

    @Test
    @Order(3)
    void 编辑时规格属性内容块全量替换() {
        GoodsAggregateSaveDto d1 = dto("AGG-003");
        d1.setSpecs(Collections.singletonList(spec("颜色", "红")));
        d1.setAttrs(Collections.singletonList(attr("材质", "实木")));
        d1.setBlocks(Collections.singletonList(imageBlock(GoodsConstants.BLOCK_SCENE_GALLERY, 1001L)));
        Goods goods = goodsService.saveAggregate(d1);
        Long goodsId = goods.getId();
        long oldSpecId = specRepository.findByGoodsIdOrderBySortNoAsc(goodsId).get(0).getId();
        long oldAttrId = attrRepository.findByGoodsIdOrderBySortNoAsc(goodsId).get(0).getId();
        long oldBlockId = blockRepository.findByGoodsIdOrderBySceneAscSortNoAsc(goodsId).get(0).getId();

        GoodsAggregateSaveDto d2 = new GoodsAggregateSaveDto();
        d2.setId(goodsId);
        d2.setGoodsCode("AGG-003");
        d2.setGoodsName("聚合商品-改");
        d2.setSpecs(Collections.singletonList(spec("尺寸", "大")));
        d2.setAttrs(Collections.singletonList(attr("产地", "广东")));
        d2.setBlocks(Collections.singletonList(imageBlock(GoodsConstants.BLOCK_SCENE_DETAIL, 1001L)));
        goodsService.saveAggregate(d2);

        assertEquals(1, specRepository.findByGoodsIdOrderBySortNoAsc(goodsId).size());
        assertEquals("尺寸", specRepository.findByGoodsIdOrderBySortNoAsc(goodsId).get(0).getSpecName());
        assertTrue(Boolean.TRUE.equals(rawDeleted("go_goods_spec", oldSpecId)), "旧规格应软删");
        assertEquals("产地", attrRepository.findByGoodsIdOrderBySortNoAsc(goodsId).get(0).getAttrName());
        assertTrue(Boolean.TRUE.equals(rawDeleted("go_goods_attr", oldAttrId)), "旧属性应软删");
        assertEquals(GoodsConstants.BLOCK_SCENE_DETAIL,
                blockRepository.findByGoodsIdOrderBySceneAscSortNoAsc(goodsId).get(0).getScene());
        assertTrue(Boolean.TRUE.equals(rawDeleted("go_goods_block", oldBlockId)), "旧内容块应软删");
    }

    @Test
    @Order(4)
    void SKU不可跨商品() {
        GoodsAggregateSaveDto d1 = dto("AGG-004-A");
        d1.setSkus(Collections.singletonList(sku(null, "SKU-X", "红")));
        Goods goodsA = goodsService.saveAggregate(d1);
        Long skuAId = skuRepository.findByGoodsId(goodsA.getId()).get(0).getId();

        GoodsAggregateSaveDto d2 = dto("AGG-004-B");
        d2.setSkus(Collections.singletonList(sku(skuAId, "SKU-X", "红")));
        assertThrows(com.sfi.matrix.boot.core.exception.BizException.class,
                () -> goodsService.saveAggregate(d2), "B 商品带 A 商品的 SKU id 应被拒绝");
    }

    @Test
    @Order(5)
    void 详情查询商品不存在抛异常() {
        assertThrows(com.sfi.matrix.boot.core.exception.BizException.class,
                () -> goodsService.getDetail(-1L));
    }

    /** 绕过 JPA 逻辑删除过滤器，直接读库确认记录物理仍在且 deleted 标记。 */
    private Boolean rawDeleted(String table, Long id) {
        Object v = entityManager.createNativeQuery("select deleted from " + table + " where id = :id")
                .setParameter("id", id)
                .getSingleResult();
        if (v == null) {
            return null;
        }
        if (v instanceof Boolean) {
            return (Boolean) v;
        }
        return ((Number) v).intValue() == 1;
    }
}
