package com.sfi.matrix.app.goods;

import com.sfi.matrix.app.goods.constant.GoodsConstants;
import com.sfi.matrix.app.goods.dto.GoodsBlockSaveDto;
import com.sfi.matrix.app.goods.dto.GoodsBlockVO;
import com.sfi.matrix.app.goods.dto.content.HtmlContent;
import com.sfi.matrix.app.goods.dto.content.ImageContent;
import com.sfi.matrix.app.goods.dto.content.TextContent;
import com.sfi.matrix.app.goods.dto.content.VideoContent;
import com.sfi.matrix.app.goods.entity.Goods;
import com.sfi.matrix.app.goods.entity.GoodsBlock;
import com.sfi.matrix.app.goods.repository.GoodsBlockRepository;
import com.sfi.matrix.app.goods.repository.GoodsRepository;
import com.sfi.matrix.app.goods.service.GoodsBlockService;
import com.sfi.matrix.app.support.dto.FileDTO;
import com.sfi.matrix.app.support.service.file.FileService;
import com.sfi.matrix.boot.core.exception.BizException;
import com.sfi.matrix.boot.core.identity.LoginContext;
import com.sfi.matrix.boot.core.identity.LoginUser;
import com.sfi.matrix.boot.core.util.JsonUtils;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * 商品内容块测试：scene/type 分类、四种正文规范、入库清洗、URL 注入、租户隔离、入参校验。
 *
 * @author lianghang
 */
@SpringBootTest(classes = StockServiceTest.TestApp.class, properties = {
        "spring.datasource.url=jdbc:h2:mem:goods-block;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE"
})
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class GoodsBlockServiceTest {

    @MockBean
    FileService fileService;

    @Autowired GoodsBlockService blockService;
    @Autowired GoodsBlockRepository blockRepository;
    @Autowired GoodsRepository goodsRepository;

    private static final String TENANT = "T-BLOCK-TEST";
    private Long goodsId;

    @BeforeEach
    void setUp() {
        LoginUser user = new LoginUser();
        user.setAccountId(1L);
        user.setTenantId(TENANT);
        LoginContext.set(user);

        blockRepository.deleteAll();
        goodsRepository.deleteAll();

        Goods goods = new Goods();
        goods.setTenantId(TENANT);
        goods.setGoodsCode("B-G-001");
        goods.setGoodsName("图文测试商品");
        goodsId = goodsRepository.save(goods).getId();

        when(fileService.get(1001L)).thenReturn(file(1001L));
        when(fileService.get(1002L)).thenReturn(file(1002L));
    }

    private FileDTO file(Long id) {
        FileDTO dto = new FileDTO();
        dto.setId(id);
        dto.setUrl("https://cdn.example.com/f/" + id);
        dto.setThumbUrl("https://cdn.example.com/f/" + id + "?t=1");
        return dto;
    }

    @AfterEach
    void tearDown() {
        LoginContext.clear();
    }

    private GoodsBlockSaveDto dto(String scene, String type, Object content, int sortNo) {
        GoodsBlockSaveDto d = new GoodsBlockSaveDto();
        d.setGoodsId(goodsId);
        d.setScene(scene);
        d.setType(type);
        d.setContent(content);
        d.setSortNo(sortNo);
        return d;
    }

    @Test
    @Order(1)
    void 四种正文按类型入库并还原为固定对象() {
        ImageContent img = new ImageContent();
        img.setFileId(1001L);
        img.setTitle("主图一");
        blockService.saveDto(dto(GoodsConstants.BLOCK_SCENE_GALLERY, GoodsConstants.BLOCK_TYPE_IMAGE, img, 0));

        VideoContent video = new VideoContent();
        video.setFileId(1002L);
        video.setCoverFileId(1001L);
        video.setTitle("介绍视频");
        blockService.saveDto(dto(GoodsConstants.BLOCK_SCENE_DETAIL, GoodsConstants.BLOCK_TYPE_VIDEO, video, 1));

        TextContent text = new TextContent();
        text.setText("纯文字介绍");
        blockService.saveDto(dto(GoodsConstants.BLOCK_SCENE_DETAIL, GoodsConstants.BLOCK_TYPE_TEXT, text, 2));

        HtmlContent html = new HtmlContent();
        html.setHtml("<p>富文本</p>");
        blockService.saveDto(dto(GoodsConstants.BLOCK_SCENE_DETAIL, GoodsConstants.BLOCK_TYPE_HTML, html, 3));

        List<GoodsBlockVO> all = blockService.listByGoods(goodsId);
        assertEquals(4, all.size());

        // 按 scene 字母序分组：DETAIL 在前（sort 1/2/3），GALLERY 在后（sort 0）
        GoodsBlockVO videoVo = all.get(0);
        assertEquals(GoodsConstants.BLOCK_SCENE_DETAIL, videoVo.getScene());
        assertTrue(videoVo.getContent() instanceof VideoContent);
        VideoContent videoBack = (VideoContent) videoVo.getContent();
        assertEquals(1002L, videoBack.getFileId());
        assertEquals("https://cdn.example.com/f/1002", videoBack.getUrl());
        assertEquals("https://cdn.example.com/f/1001", videoBack.getCoverUrl());

        assertTrue(all.get(1).getContent() instanceof TextContent);
        assertEquals("纯文字介绍", ((TextContent) all.get(1).getContent()).getText());
        assertTrue(all.get(2).getContent() instanceof HtmlContent);
        assertEquals("<p>富文本</p>", ((HtmlContent) all.get(2).getContent()).getHtml());

        GoodsBlockVO imageVo = all.get(3);
        assertEquals(GoodsConstants.BLOCK_SCENE_GALLERY, imageVo.getScene());
        assertTrue(imageVo.getContent() instanceof ImageContent);
        ImageContent imageBack = (ImageContent) imageVo.getContent();
        assertEquals(1001L, imageBack.getFileId());
        assertEquals("https://cdn.example.com/f/1001", imageBack.getUrl());
        assertEquals("https://cdn.example.com/f/1001?t=1", imageBack.getThumbUrl());
    }

    @Test
    @Order(2)
    void 按展示位置分组且按排序号排列() {
        ImageContent a = new ImageContent(); a.setFileId(1001L);
        ImageContent b = new ImageContent(); b.setFileId(1002L);
        blockService.saveDto(dto(GoodsConstants.BLOCK_SCENE_DETAIL, GoodsConstants.BLOCK_TYPE_IMAGE, b, 20));
        blockService.saveDto(dto(GoodsConstants.BLOCK_SCENE_DETAIL, GoodsConstants.BLOCK_TYPE_IMAGE, a, 10));
        blockService.saveDto(dto(GoodsConstants.BLOCK_SCENE_GALLERY, GoodsConstants.BLOCK_TYPE_IMAGE, a, 0));

        List<GoodsBlockVO> gallery = blockService.listByGoodsAndScene(goodsId, GoodsConstants.BLOCK_SCENE_GALLERY);
        assertEquals(1, gallery.size());

        List<GoodsBlockVO> detail = blockService.listByGoodsAndScene(goodsId, GoodsConstants.BLOCK_SCENE_DETAIL);
        assertEquals(2, detail.size());
        assertEquals(10, detail.get(0).getSortNo());
        assertEquals(20, detail.get(1).getSortNo());
    }

    @Test
    @Order(3)
    void 入库只存稳定字段不落url() {
        ImageContent img = new ImageContent();
        img.setFileId(1001L);
        img.setTitle("主图");
        img.setUrl("前端伪造的地址");
        img.setThumbUrl("前端伪造缩略图");
        GoodsBlock saved = blockService.saveDto(dto(GoodsConstants.BLOCK_SCENE_GALLERY, GoodsConstants.BLOCK_TYPE_IMAGE, img, 0));

        Map<?, ?> stored = JsonUtils.toMap(saved.getContent());
        assertTrue(stored.containsKey("fileId"));
        assertEquals("主图", stored.get("title"));
        assertFalse(stored.containsKey("url"), "url 不应入库");
        assertFalse(stored.containsKey("thumbUrl"), "thumbUrl 不应入库");

        GoodsBlockVO vo = blockService.listByGoods(goodsId).get(0);
        assertEquals("https://cdn.example.com/f/1001", ((ImageContent) vo.getContent()).getUrl());
    }

    @Test
    @Order(4)
    void 视频正文只存两个文件id与标题() {
        VideoContent video = new VideoContent();
        video.setFileId(1002L);
        video.setCoverFileId(1001L);
        video.setTitle("标题");
        video.setUrl("伪造");
        GoodsBlock saved = blockService.saveDto(dto(GoodsConstants.BLOCK_SCENE_DETAIL, GoodsConstants.BLOCK_TYPE_VIDEO, video, 0));

        Map<?, ?> stored = JsonUtils.toMap(saved.getContent());
        assertFalse(stored.containsKey("url"));
        assertFalse(stored.containsKey("coverUrl"));
        assertTrue(stored.containsKey("fileId"));
        assertTrue(stored.containsKey("coverFileId"));
    }

    @Test
    @Order(5)
    void 非法scene与type被拒绝() {
        assertThrows(BizException.class, () ->
                blockService.saveDto(dto("UNKNOWN", GoodsConstants.BLOCK_TYPE_TEXT, text(), 0)));
        assertThrows(BizException.class, () ->
                blockService.saveDto(dto(GoodsConstants.BLOCK_SCENE_DETAIL, "UNKNOWN", text(), 0)));
    }

    @Test
    @Order(6)
    void 各类型必填字段校验() {
        Map<String, Object> emptyImage = new HashMap<>();
        assertThrows(BizException.class, () ->
                blockService.saveDto(dto(GoodsConstants.BLOCK_SCENE_GALLERY, GoodsConstants.BLOCK_TYPE_IMAGE, emptyImage, 0)));

        Map<String, Object> emptyVideo = new HashMap<>();
        assertThrows(BizException.class, () ->
                blockService.saveDto(dto(GoodsConstants.BLOCK_SCENE_DETAIL, GoodsConstants.BLOCK_TYPE_VIDEO, emptyVideo, 0)));

        Map<String, Object> emptyText = new HashMap<>();
        assertThrows(BizException.class, () ->
                blockService.saveDto(dto(GoodsConstants.BLOCK_SCENE_DETAIL, GoodsConstants.BLOCK_TYPE_TEXT, emptyText, 0)));

        Map<String, Object> emptyHtml = new HashMap<>();
        assertThrows(BizException.class, () ->
                blockService.saveDto(dto(GoodsConstants.BLOCK_SCENE_DETAIL, GoodsConstants.BLOCK_TYPE_HTML, emptyHtml, 0)));
    }

    @Test
    @Order(7)
    void 租户隔离() {
        ImageContent img = new ImageContent(); img.setFileId(1001L);
        blockService.saveDto(dto(GoodsConstants.BLOCK_SCENE_GALLERY, GoodsConstants.BLOCK_TYPE_IMAGE, img, 0));

        LoginUser other = new LoginUser();
        other.setAccountId(2L);
        other.setTenantId("T-OTHER");
        LoginContext.set(other);
        assertTrue(blockService.listByGoods(goodsId).isEmpty(), "其他租户不应看到内容块");

        LoginUser back = new LoginUser();
        back.setAccountId(1L);
        back.setTenantId(TENANT);
        LoginContext.set(back);
        assertEquals(1, blockService.listByGoods(goodsId).size());
    }

    /** 单个文件查询失败只让该项无地址，不影响其他内容块与整页。 */
    @Test
    @Order(8)
    void 单个文件查询失败只让该项无地址() {
        // 1002 的 stub 改为抛异常：模拟图片记录在文件服务里查不到
        when(fileService.get(1002L)).thenThrow(
                BizException.of(com.sfi.matrix.boot.core.exception.GlobalErrorCode.NOT_FOUND, "文件记录不存在"));

        ImageContent broken = new ImageContent();
        broken.setFileId(1002L);
        blockService.saveDto(dto(GoodsConstants.BLOCK_SCENE_DETAIL, GoodsConstants.BLOCK_TYPE_IMAGE, broken, 0));
        ImageContent normal = new ImageContent();
        normal.setFileId(1001L);
        blockService.saveDto(dto(GoodsConstants.BLOCK_SCENE_GALLERY, GoodsConstants.BLOCK_TYPE_IMAGE, normal, 0));

        List<GoodsBlockVO> all = blockService.listByGoods(goodsId);
        assertEquals(2, all.size(), "查询失败不应导致整页丢失");

        // 坏图：fileId 保留、地址为空
        GoodsBlockVO brokenVo = all.stream()
                .filter(v -> GoodsConstants.BLOCK_SCENE_DETAIL.equals(v.getScene()))
                .findFirst().orElseThrow(AssertionError::new);
        ImageContent brokenBack = (ImageContent) brokenVo.getContent();
        assertEquals(1002L, brokenBack.getFileId());
        assertNull(brokenBack.getUrl(), "查不到的文件只应没有地址");
        assertNull(brokenBack.getThumbUrl());

        // 好图：地址正常注入，不受坏图影响
        GoodsBlockVO normalVo = all.stream()
                .filter(v -> GoodsConstants.BLOCK_SCENE_GALLERY.equals(v.getScene()))
                .findFirst().orElseThrow(AssertionError::new);
        assertEquals("https://cdn.example.com/f/1001", ((ImageContent) normalVo.getContent()).getUrl());
    }

    private TextContent text() {
        TextContent t = new TextContent();
        t.setText("文字");
        return t;
    }
}
