package com.sfi.matrix.app.iam.controller;

import com.sfi.matrix.boot.core.annotation.OperateLog;
import com.sfi.matrix.app.iam.constant.IamConstants;
import com.sfi.matrix.app.iam.dto.AssignMenusRequest;
import com.sfi.matrix.app.iam.dto.PackageRequest;
import com.sfi.matrix.app.iam.entity.SysTenantPackage;
import com.sfi.matrix.app.iam.plan.PackageListPlan;
import com.sfi.matrix.app.iam.service.IamService;
import com.sfi.matrix.app.iam.service.PackageService;
import com.sfi.matrix.boot.core.request.IdRequest;
import com.sfi.matrix.boot.core.result.R;
import com.sfi.matrix.boot.web.crud.SearchPlan;
import com.sfi.matrix.boot.web.crud.BaseCrudController;
import com.sfi.matrix.boot.data.search.query.SearchExecutor;
import com.sfi.matrix.boot.web.security.permission.CrudPerm;
import com.sfi.matrix.boot.web.security.permission.RequirePerm;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import javax.validation.Valid;

/**
 * 套餐接口：list/get/delete 走 CRUD 基类；套餐菜单授权属跨实体编排，保留 IamService。
 *
 * @author lianghang
 */
@RequirePerm(IamConstants.PERM_PACKAGE)
@CrudPerm(list = IamConstants.PERM_PACKAGE, get = IamConstants.PERM_PACKAGE, save = IamConstants.PERM_PACKAGE, delete = IamConstants.PERM_PACKAGE)
@RestController
@RequestMapping("/api/iam/package")
@SearchPlan({PackageListPlan.class})
public class PackageController extends BaseCrudController<SysTenantPackage, PackageRequest, PackageService> {

    private final IamService iamService;

    public PackageController(PackageService service, IamService iamService, SearchExecutor searchExecutor) {
        super(service, SysTenantPackage.class, searchExecutor);
        this.iamService = iamService;
    }

    /** 套餐是平台级元数据：仅平台超管可增删改/授权。 */
    private void assertPlatformAdmin() {
        boolean ok = com.sfi.matrix.boot.core.identity.LoginContext.currentOrNull() != null
                && com.sfi.matrix.boot.core.identity.LoginContext.current().getRoles() != null
                && com.sfi.matrix.boot.core.identity.LoginContext.current()
                        .getRoles().contains(IamConstants.PLATFORM_ADMIN_ROLE_CODE);
        if (!ok) {
            throw new IllegalArgumentException("仅平台超管可管理套餐");
        }
    }

    @Override
    @OperateLog(module = "套餐管理", operation = "新增/修改套餐")
    @PostMapping("/save")
    public R<SysTenantPackage> save(@Valid @RequestBody PackageRequest req) {
        assertPlatformAdmin();
        if (req.getId() == null) {
            return R.ok(service.create(req.getPackageCode(), req.getPackageName(), req.getRemark()));
        }
        return R.ok(service.update(req.getId(), req.getPackageName(), req.getRemark(), req.getStatus()));
    }

    @Override
    @OperateLog(module = "套餐管理", operation = "删除套餐")
    @PostMapping("/delete")
    public R<Void> delete(@Valid @RequestBody IdRequest req) {
        assertPlatformAdmin();
        return super.delete(req);
    }

    @GetMapping("/menus")
    public R<List<Long>> menus(@RequestParam Long packageId) {
        return R.ok(iamService.packageMenuIds(packageId));
    }

    @OperateLog(module = "套餐管理", operation = "分配套餐菜单")
    @PostMapping("/assign-menus")
    public R<Void> assignMenus(@Valid @RequestBody AssignMenusRequest req) {
        assertPlatformAdmin();
        iamService.assignPackageMenus(req.getPackageId(), req.getMenuIds());
        return R.ok();
    }
}
