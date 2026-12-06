package com.sfi.matrix.app.support.controller;

import com.sfi.matrix.app.support.constant.SupportConstants;
import com.sfi.matrix.boot.web.security.permission.CrudPerm;
import com.sfi.matrix.boot.web.security.permission.RequirePerm;
import com.sfi.matrix.boot.core.annotation.OperateLog;
import com.sfi.matrix.app.support.dto.ConfigCreateRequest;
import com.sfi.matrix.app.support.dto.ConfigSecretRequest;
import com.sfi.matrix.app.support.dto.ConfigUpdateRequest;
import com.sfi.matrix.app.support.dto.ConfigVO;
import com.sfi.matrix.app.support.entity.SysConfig;
import com.sfi.matrix.app.support.service.ConfigService;
import com.sfi.matrix.boot.core.exception.BizException;
import com.sfi.matrix.boot.core.exception.GlobalErrorCode;
import com.sfi.matrix.boot.core.request.IdRequest;
import com.sfi.matrix.boot.core.result.PageResult;
import com.sfi.matrix.boot.core.result.R;
import com.sfi.matrix.boot.core.identity.LoginContext;
import com.sfi.matrix.boot.core.identity.LoginUser;
import com.sfi.matrix.boot.web.crud.BaseCrudController;
import com.sfi.matrix.boot.web.crud.BaseCrudController.ListContext;
import com.sfi.matrix.boot.data.search.query.SearchExecutor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.ArrayList;
import java.util.List;

/**
 * 系统参数接口。
 *
 * <p>读端点（基类 list/get + value/values）敏感值出口一律经
 * {@link ConfigService#toVO} / {@link ConfigService#valueOf} 替换为占位符（真实值由
 * needEncrypt 字段表达是否敏感）；只有 GET /secret 返回明文（独立权限+审计）。写端点拆成
 * create（纯新增）/update（基础信息，不碰 sensitive）/secret（敏感值与标志，独立权限+审计）
 * /delete，基类 save 已覆盖为拒绝。</p>
 *
 * @author lianghang
 */
@RequirePerm(SupportConstants.PERM_CONFIG)
@CrudPerm(list = SupportConstants.PERM_CONFIG, get = SupportConstants.PERM_CONFIG, save = SupportConstants.PERM_CONFIG_SAVE, delete = SupportConstants.PERM_CONFIG_SAVE)
@RestController
@RequestMapping("/api/config")
public class ConfigController extends BaseCrudController<SysConfig, ConfigCreateRequest, ConfigService> {

    public ConfigController(ConfigService service, SearchExecutor searchExecutor) {
        super(service, SysConfig.class, searchExecutor);
    }

    /** save 已停用：新增走 /create，修改走 /update 或 /secret。 */
    @Override
    @RequirePerm(SupportConstants.PERM_CONFIG_SAVE)
    @PostMapping("/save")
    public R<SysConfig> save(@Valid @RequestBody ConfigCreateRequest dto) {
        throw BizException.of(GlobalErrorCode.BAD_REQUEST,
                "未授权访问");
    }

    @RequirePerm(SupportConstants.PERM_CONFIG_SAVE)
    @PostMapping("/create")
    @OperateLog(module = "参数管理", operation = "新增系统参数")
    public R<ConfigVO> create(@Valid @RequestBody ConfigCreateRequest req) {
        return R.ok(service.toVO(service.create(req)));
    }

    @RequirePerm(SupportConstants.PERM_CONFIG_SAVE)
    @PostMapping("/update")
    @OperateLog(module = "参数管理", operation = "修改系统参数")
    public R<ConfigVO> update(@Valid @RequestBody ConfigUpdateRequest req) {
        return R.ok(service.toVO(service.update(req)));
    }

    /** 敏感值与标志的唯一写入口，独立权限点 + 审计。 */
    @RequirePerm(SupportConstants.PERM_CONFIG_SECRET)
    @PostMapping("/secret")
    @OperateLog(module = "参数管理", operation = "修改敏感参数")
    public R<ConfigVO> secret(@Valid @RequestBody ConfigSecretRequest req) {
        return R.ok(service.toVO(service.updateSecret(req)));
    }

    /** 敏感明文读取，独立权限点 + 审计。 */
    @RequirePerm(SupportConstants.PERM_CONFIG_SECRET)
    @GetMapping("/secret")
    @OperateLog(module = "参数管理", operation = "读取敏感参数明文")
    public R<String> secretPlain(@RequestParam("id") Long id) {
        return R.ok(service.secretPlain(id));
    }

    @Override
    @OperateLog(module = "参数管理", operation = "删除系统参数")
    @RequirePerm(SupportConstants.PERM_CONFIG_SAVE)
    @PostMapping("/delete")
    public R<Void> delete(@Valid @RequestBody IdRequest req) {
        return super.delete(req);
    }

    /** 详情出口遮蔽敏感值：经基类 detailOf 钩子转对外视图，不覆盖 get 签名。 */
    @Override
    protected Object detailOf(SysConfig entity) {
        return service.toVO(entity);
    }

    /** 列表出口遮蔽敏感值：整体转成对外视图。 */
    @Override
    protected PageResult<?> rewriteList(PageResult<?> result, ListContext ctx) {
        List<Object> views = new ArrayList<>();
        for (Object item : result.getList()) {
            if (item instanceof SysConfig) {
                views.add(service.toVO((SysConfig) item));
            } else {
                views.add(item);
            }
        }
        return PageResult.of(views, result.getTotal(), result.getPageNo(), result.getPageSize());
    }

    /**
     * 单值取值：group 可选（空走 DEFAULT），敏感值返回占位符、非敏感返回明文。
     * 例：/value?configKey=apiKey&group=wechat.pay
     */
    @GetMapping("/value")
    public R<Object> value(@RequestParam String configKey,
                           @RequestParam(required = false) String group) {
        SysConfig entry = service.valueEntry(group, configKey, LoginContext.currentTenantIdOrNull());
        return R.ok(service.valueOf(entry));
    }

    /**
     * 整组取值：group 可选（空走 DEFAULT），返回该组全部参数视图（带平台兜底）。
     * 例：/values?group=wechat.pay
     */
    @GetMapping("/values")
    public R<List<ConfigVO>> values(@RequestParam(required = false) String group) {
        List<ConfigVO> views = new ArrayList<>();
        for (SysConfig c : service.listByGroup(group, LoginContext.currentTenantIdOrNull())) {
            views.add(service.toVO(c));
        }
        return R.ok(views);
    }

}
