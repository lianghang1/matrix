package com.sfi.matrix.app.goods.service;

import com.sfi.matrix.app.goods.constant.GoodsConstants;
import com.sfi.matrix.app.goods.dto.GoodsBlockSaveDto;
import com.sfi.matrix.app.goods.dto.GoodsBlockVO;
import com.sfi.matrix.app.goods.dto.content.GoodsBlockContent;
import com.sfi.matrix.app.goods.dto.content.HtmlContent;
import com.sfi.matrix.app.goods.dto.content.ImageContent;
import com.sfi.matrix.app.goods.dto.content.TextContent;
import com.sfi.matrix.app.goods.dto.content.VideoContent;
import com.sfi.matrix.app.goods.entity.GoodsBlock;
import com.sfi.matrix.app.goods.repository.GoodsBlockRepository;
import com.sfi.matrix.app.support.dto.FileDTO;
import com.sfi.matrix.app.support.service.file.FileService;
import com.sfi.matrix.boot.core.exception.BizException;
import com.sfi.matrix.boot.core.identity.LoginContext;
import com.sfi.matrix.boot.core.util.JsonUtils;
import com.sfi.matrix.boot.data.jpa.service.BaseService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 商品内容块服务：按 scene 归类、按 type 校验并存储对应结构的正文 JSON，
 * 读取时还原为固定对象并注入文件可访问地址。
 *
 * @author lianghang
 */
@Service
public class GoodsBlockService extends BaseService<GoodsBlock> {

    private final GoodsBlockRepository blockRepository;
    private final FileService fileService;

    public GoodsBlockService(GoodsBlockRepository blockRepository, FileService fileService) {
        super(blockRepository);
        this.blockRepository = blockRepository;
        this.fileService = fileService;
    }

    @Override
    public GoodsBlock save(GoodsBlock block) {
        if (block.getTenantId() == null || block.getTenantId().isEmpty()) {
            block.setTenantId(LoginContext.currentTenantId());
        }
        return blockRepository.save(block);
    }

    /** 保存内容块：校验 scene/type，按 type 归一化正文后入库。 */
    @Transactional(rollbackFor = Exception.class)
    public GoodsBlock saveDto(GoodsBlockSaveDto dto) {
        return blockRepository.save(buildEntity(dto));
    }

    /** 按商品全量替换内容块：先逻辑删除旧块，再写入本次提交的全部块。 */
    @Transactional(rollbackFor = Exception.class)
    public void replaceByGoods(Long goodsId, List<GoodsBlockSaveDto> dtos) {
        for (GoodsBlock old : blockRepository.findByGoodsIdOrderBySceneAscSortNoAsc(goodsId)) {
            delete(old.getId());
        }
        if (dtos != null) {
            for (GoodsBlockSaveDto dto : dtos) {
                dto.setGoodsId(goodsId);
                blockRepository.save(buildEntity(dto));
            }
        }
    }

    /** DTO → 实体：校验并归一化正文，goodsId/租户以服务端为准。 */
    private GoodsBlock buildEntity(GoodsBlockSaveDto dto) {
        checkScene(dto.getScene());
        checkType(dto.getType());
        GoodsBlockContent content = parseContent(dto.getType(), dto.getContent());
        GoodsBlock block = new GoodsBlock();
        block.setId(dto.getId());
        block.setTenantId(LoginContext.currentTenantId());
        block.setGoodsId(dto.getGoodsId());
        block.setScene(dto.getScene());
        block.setType(dto.getType());
        block.setContent(normalizeForStorage(content));
        block.setSortNo(dto.getSortNo() == null ? 0 : dto.getSortNo());
        return block;
    }

    /** 按商品查全部内容块（还原正文并注入地址）。 */
    public List<GoodsBlockVO> listByGoods(Long goodsId) {
        return toVO(blockRepository.findByGoodsIdOrderBySceneAscSortNoAsc(goodsId));
    }

    /** 按商品与展示位置查内容块。 */
    public List<GoodsBlockVO> listByGoodsAndScene(Long goodsId, String scene) {
        return toVO(blockRepository.findByGoodsIdAndSceneOrderBySortNoAsc(goodsId, scene));
    }

    private List<GoodsBlockVO> toVO(List<GoodsBlock> blocks) {
        return blocks.stream().map(b -> {
            GoodsBlockVO vo = new GoodsBlockVO();
            vo.setId(b.getId());
            vo.setGoodsId(b.getGoodsId());
            vo.setScene(b.getScene());
            vo.setType(b.getType());
            vo.setSortNo(b.getSortNo());
            vo.setContent(toContent(b.getType(), b.getContent()));
            return vo;
        }).collect(Collectors.toList());
    }

    // ==================== 正文解析与归一化 ====================

    /** 入参 Object → 对应 type 的强类型对象，并校验必填字段。 */
    private GoodsBlockContent parseContent(String type, Object raw) {
        switch (type) {
            case GoodsConstants.BLOCK_TYPE_IMAGE: {
                ImageContent c = JsonUtils.convertValue(raw, ImageContent.class);
                if (c.getFileId() == null) {
                    throw BizException.of(com.sfi.matrix.boot.core.exception.GlobalErrorCode.BAD_REQUEST, "图片 fileId 不能为空");
                }
                return c;
            }
            case GoodsConstants.BLOCK_TYPE_VIDEO: {
                VideoContent c = JsonUtils.convertValue(raw, VideoContent.class);
                if (c.getFileId() == null) {
                    throw BizException.of(com.sfi.matrix.boot.core.exception.GlobalErrorCode.BAD_REQUEST, "视频 fileId 不能为空");
                }
                return c;
            }
            case GoodsConstants.BLOCK_TYPE_TEXT: {
                TextContent c = JsonUtils.convertValue(raw, TextContent.class);
                if (c.getText() == null || c.getText().trim().isEmpty()) {
                    throw BizException.of(com.sfi.matrix.boot.core.exception.GlobalErrorCode.BAD_REQUEST, "文字内容不能为空");
                }
                return c;
            }
            case GoodsConstants.BLOCK_TYPE_HTML: {
                HtmlContent c = JsonUtils.convertValue(raw, HtmlContent.class);
                if (c.getHtml() == null || c.getHtml().trim().isEmpty()) {
                    throw BizException.of(com.sfi.matrix.boot.core.exception.GlobalErrorCode.BAD_REQUEST, "富文本内容不能为空");
                }
                return c;
            }
            default:
                throw BizException.of(com.sfi.matrix.boot.core.exception.GlobalErrorCode.BAD_REQUEST, "不支持的内容类型：" + type);
        }
    }

    /** 入库前清除由读取侧注入的地址字段，只保留稳定字段。 */
    private String normalizeForStorage(GoodsBlockContent content) {
        if (content instanceof ImageContent) {
            ImageContent c = (ImageContent) content;
            c.setUrl(null);
            c.setThumbUrl(null);
        } else if (content instanceof VideoContent) {
            VideoContent c = (VideoContent) content;
            c.setUrl(null);
            c.setCoverUrl(null);
        }
        return JsonUtils.toJson(content);
    }

    /** 出库：JSON → 对应强类型对象，并注入文件可访问地址。 */
    private Object toContent(String type, String json) {
        if (json == null || json.trim().isEmpty()) {
            return null;
        }
        switch (type) {
            case GoodsConstants.BLOCK_TYPE_IMAGE: {
                ImageContent c = JsonUtils.fromJson(json, ImageContent.class);
                FileDTO file = fileOf(c.getFileId());
                if (file != null) {
                    c.setUrl(file.getUrl());
                    c.setThumbUrl(file.getThumbUrl());
                }
                return c;
            }
            case GoodsConstants.BLOCK_TYPE_VIDEO: {
                VideoContent c = JsonUtils.fromJson(json, VideoContent.class);
                FileDTO file = fileOf(c.getFileId());
                FileDTO cover = fileOf(c.getCoverFileId());
                if (file != null) {
                    c.setUrl(file.getUrl());
                }
                if (cover != null) {
                    c.setCoverUrl(cover.getUrl());
                }
                return c;
            }
            case GoodsConstants.BLOCK_TYPE_TEXT:
                return JsonUtils.fromJson(json, TextContent.class);
            case GoodsConstants.BLOCK_TYPE_HTML:
                return JsonUtils.fromJson(json, HtmlContent.class);
            default:
                return json;
        }
    }

    // ==================== 文件地址解析 ====================

    /** 单个文件查询失败时返回 null，仅使该内容块无地址，不影响其他内容块。 */
    private FileDTO fileOf(Long fileId) {
        if (fileId == null) {
            return null;
        }
        try {
            return fileService.get(fileId);
        } catch (BizException e) {
            return null;
        }
    }

    private void checkScene(String scene) {
        if (!GoodsConstants.BLOCK_SCENE_GALLERY.equals(scene)
                && !GoodsConstants.BLOCK_SCENE_DETAIL.equals(scene)) {
            throw BizException.of(com.sfi.matrix.boot.core.exception.GlobalErrorCode.BAD_REQUEST,
                    "展示位置只能是 GALLERY 或 DETAIL");
        }
    }

    private void checkType(String type) {
        if (!GoodsConstants.BLOCK_TYPE_IMAGE.equals(type)
                && !GoodsConstants.BLOCK_TYPE_VIDEO.equals(type)
                && !GoodsConstants.BLOCK_TYPE_TEXT.equals(type)
                && !GoodsConstants.BLOCK_TYPE_HTML.equals(type)) {
            throw BizException.of(com.sfi.matrix.boot.core.exception.GlobalErrorCode.BAD_REQUEST,
                    "内容类型只能是 IMAGE/VIDEO/TEXT/HTML");
        }
    }
}
