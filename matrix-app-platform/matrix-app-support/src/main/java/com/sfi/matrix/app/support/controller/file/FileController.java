package com.sfi.matrix.app.support.controller.file;

import cn.zhxu.bs.FieldOps;
import cn.zhxu.bs.util.MapBuilder;
import cn.zhxu.bs.util.MapUtils;
import com.sfi.matrix.app.support.constant.SupportConstants;
import com.sfi.matrix.boot.web.security.permission.RequirePerm;
import com.sfi.matrix.boot.core.annotation.OperateLog;
import com.sfi.matrix.app.support.dto.FileDTO;
import com.sfi.matrix.app.support.dto.FileUploadForm;
import com.sfi.matrix.app.support.dto.MultipartInitiateRequest;
import com.sfi.matrix.app.support.dto.MultipartInitCommand;
import com.sfi.matrix.app.support.dto.MultipartPartCommand;
import com.sfi.matrix.app.support.dto.MultipartPartForm;
import com.sfi.matrix.app.support.dto.UploadCommand;
import com.sfi.matrix.app.support.entity.SysFile;
import com.sfi.matrix.app.support.entity.SysFilePart;
import com.sfi.matrix.app.support.service.file.FileService;
import com.sfi.matrix.boot.core.request.IdRequest;
import com.sfi.matrix.boot.core.request.PageParam;
import com.sfi.matrix.boot.core.result.PageResult;
import com.sfi.matrix.boot.core.result.R;
import com.sfi.matrix.boot.core.util.PageParams;
import com.sfi.matrix.boot.data.search.query.SearchExecutor;
import org.dromara.x.file.storage.core.upload.MultipartUploadSupportInfo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 文件业务接口：上传、查询与分片上传。
 *
 * @author lianghang
 */
@RequirePerm(SupportConstants.PERM_FILE)
@RestController
@RequestMapping("/api/file")
public class FileController {

    private final FileService service;
    private final SearchExecutor searchExecutor;

    public FileController(FileService service, SearchExecutor searchExecutor) {
        this.service = service;
        this.searchExecutor = searchExecutor;
    }

    /** 上传：文件与缩略图走 multipart，其余字段进表单 DTO */
    @OperateLog(module = "文件管理", operation = "上传文件")
    @RequirePerm(SupportConstants.PERM_FILE_SAVE)
    @PostMapping("/upload")
    public R<FileDTO> upload(@RequestPart("file") MultipartFile file,
                             @RequestPart(value = "thumbnail", required = false) MultipartFile thumbnail,
                             @Valid @ModelAttribute FileUploadForm form) {
        UploadCommand cmd = new UploadCommand();
        cmd.setSource(file);
        cmd.setOriginalFilename(file.getOriginalFilename());
        cmd.setConfigId(form.getConfigId());
        cmd.setChannelCode(form.getChannelCode());
        cmd.setObjectType(form.getObjectType());
        cmd.setObjectId(form.getObjectId());
        cmd.setModule(form.getModule());
        cmd.setThumbnailSource(thumbnail);
        cmd.setThumbWidth(form.getThumbWidth());
        cmd.setThumbHeight(form.getThumbHeight());
        return R.ok(service.upload(cmd));
    }

    /** 按 id 查询成功文件 DTO（含可访问地址） */
    @GetMapping("/get")
    public R<FileDTO> get(@RequestParam("id") Long id) {
        return R.ok(service.get(id));
    }

    /** 按业务对象查询成功文件 DTO 列表 */
    @GetMapping("/objects")
    public R<List<FileDTO>> objects(@RequestParam("objectType") String objectType,
                                    @RequestParam("objectId") String objectId) {
        return R.ok(service.listByObject(objectType, objectId));
    }

    /** 列表查询（分页参数走公共 PageParams，页长上限 200，仅成功分片的文件） */
    @GetMapping("/list")
    public R<PageResult<FileDTO>> list(HttpServletRequest request) {
        PageParam pageParam = PageParams.of(request, 10, 200);
        MapBuilder params = MapUtils.flatBuilder(request.getParameterMap());
        if (pageParam.getPageSize() != null && pageParam.getPageSize() != PageParam.PAGE_SIZE_NONE) {
            params.page(pageParam.getPageNo(), pageParam.getPageSize());
        }
        params.or(o -> o.field("multipartState", new Object[0]).op(FieldOps.IsNull)
                .field("multipartState", "COMPLETED").op(FieldOps.Equal));
        PageResult<SysFile> paged = searchExecutor.page(SysFile.class, params);
        List<FileDTO> list = paged.getList().stream().map(service::toDto).collect(Collectors.toList());
        return R.ok(PageResult.of(list, paged.getTotal(), paged.getPageNo(), paged.getPageSize()));
    }

    /** 查询平台是否支持手动分片上传 */
    @GetMapping("/multipart-support")
    public R<MultipartUploadSupportInfo> multipartSupport(
            @RequestParam(value = "configId", required = false) String configId,
            @RequestParam(value = "channelCode", required = false) String channelCode) {
        return R.ok(service.multipartSupport(configId, channelCode));
    }

    /** 初始化分片会话 */
    @OperateLog(module = "文件管理", operation = "初始化分片上传")
    @RequirePerm(SupportConstants.PERM_FILE_SAVE)
    @PostMapping("/initiate")
    public R<?> initiate(@Valid @RequestBody MultipartInitiateRequest req) {
        return R.ok(service.initiate(toCommand(req)));
    }

    /** 上传单片：分片文件走 multipart，索引进表单 DTO */
    @OperateLog(module = "文件管理", operation = "上传分片")
    @RequirePerm(SupportConstants.PERM_FILE_SAVE)
    @PostMapping("/upload-part")
    public R<SysFilePart> uploadPart(@RequestPart("file") MultipartFile file,
                                     @Valid @ModelAttribute MultipartPartForm form) {
        MultipartPartCommand cmd = new MultipartPartCommand();
        cmd.setFileId(form.getFileId());
        cmd.setPartNumber(form.getPartNumber());
        cmd.setSource(file);
        return R.ok(service.uploadPart(cmd));
    }

    /** 完成分片：合并并回填记录 */
    @OperateLog(module = "文件管理", operation = "完成分片上传")
    @RequirePerm(SupportConstants.PERM_FILE_SAVE)
    @PostMapping("/complete")
    public R<Void> complete(@Valid @RequestBody IdRequest req) {
        service.complete(req.getId());
        return R.ok();
    }

    /** 取消分片会话 */
    @OperateLog(module = "文件管理", operation = "取消分片上传")
    @RequirePerm(SupportConstants.PERM_FILE_SAVE)
    @PostMapping("/abort")
    public R<Void> abort(@Valid @RequestBody IdRequest req) {
        service.abort(req.getId());
        return R.ok();
    }

    /** 列举已上传分片 */
    @GetMapping("/parts")
    public R<List<SysFilePart>> parts(@RequestParam("fileId") Long fileId) {
        return R.ok(service.listParts(fileId));
    }

    private static MultipartInitCommand toCommand(MultipartInitiateRequest req) {
        MultipartInitCommand cmd = new MultipartInitCommand();
        cmd.setConfigId(req.getConfigId());
        cmd.setChannelCode(req.getChannelCode());
        cmd.setOriginalFilename(req.getOriginalFilename());
        cmd.setFileSize(req.getFileSize());
        cmd.setObjectType(req.getObjectType());
        cmd.setObjectId(req.getObjectId());
        cmd.setModule(req.getModule());
        cmd.setMetadata(req.getMetadata());
        return cmd;
    }

}
