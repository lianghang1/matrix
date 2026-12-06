package com.sfi.matrix.app.support.controller.dict;

import com.sfi.matrix.app.support.constant.SupportConstants;
import com.sfi.matrix.boot.web.security.permission.CrudPerm;
import com.sfi.matrix.boot.web.security.permission.RequirePerm;
import com.sfi.matrix.boot.core.annotation.OperateLog;
import com.sfi.matrix.app.support.dto.DictRequest;
import com.sfi.matrix.app.support.entity.SysDict;
import com.sfi.matrix.app.support.service.dict.DictService;
import com.sfi.matrix.boot.core.request.IdRequest;
import com.sfi.matrix.boot.core.result.R;
import com.sfi.matrix.boot.web.crud.BaseCrudController;
import com.sfi.matrix.boot.data.search.query.SearchExecutor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 字典接口：标准 CRUD 由 {@link BaseCrudController} 提供（list/get/save/delete）。
 *
 * @author lianghang
 */
@RequirePerm(SupportConstants.PERM_DICT)
@CrudPerm(list = SupportConstants.PERM_DICT, get = SupportConstants.PERM_DICT, save = SupportConstants.PERM_DICT_SAVE, delete = SupportConstants.PERM_DICT_SAVE)
@RestController
@RequestMapping("/api/dict")
public class DictController extends BaseCrudController<SysDict, DictRequest, DictService> {

    public DictController(DictService service, SearchExecutor searchExecutor) {
        super(service, SysDict.class, searchExecutor);
    }

    @Override
    @OperateLog(module = "字典管理", operation = "维护字典")
    @RequirePerm(SupportConstants.PERM_DICT_SAVE)
    @PostMapping("/save")
    public R<SysDict> save(@Valid @RequestBody DictRequest dto) {
        return super.save(dto);
    }

    @Override
    @OperateLog(module = "字典管理", operation = "删除字典")
    @RequirePerm(SupportConstants.PERM_DICT_SAVE)
    @PostMapping("/delete")
    public R<Void> delete(@Valid @RequestBody IdRequest req) {
        return super.delete(req);
    }
}
