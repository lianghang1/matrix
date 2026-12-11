package com.sfi.matrix.app.goods.service;

import com.sfi.matrix.app.goods.entity.Warehouse;
import com.sfi.matrix.app.goods.repository.WarehouseRepository;
import com.sfi.matrix.boot.core.exception.BizException;
import com.sfi.matrix.boot.core.exception.GlobalErrorCode;
import com.sfi.matrix.boot.core.identity.LoginContext;
import com.sfi.matrix.boot.data.jpa.service.BaseService;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * 仓库服务：编码唯一，默认启用。
 *
 * @author lianghang
 */
@Service
public class WarehouseService extends BaseService<Warehouse> {

    private final WarehouseRepository warehouseRepository;

    public WarehouseService(WarehouseRepository warehouseRepository) {
        super(warehouseRepository);
        this.warehouseRepository = warehouseRepository;
    }

    @Override
    public Warehouse save(Warehouse warehouse) {
        if (warehouse.getTenantId() == null || warehouse.getTenantId().isEmpty()) {
            warehouse.setTenantId(LoginContext.currentTenantId());
        }
        if (warehouse.getWarehouseCode() == null || warehouse.getWarehouseCode().trim().isEmpty()) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "仓库编码不能为空");
        }
        Optional<Warehouse> exists = warehouseRepository.findByWarehouseCode(warehouse.getWarehouseCode());
        if (exists.isPresent() && !exists.get().getId().equals(warehouse.getId())) {
            throw BizException.of(GlobalErrorCode.BAD_REQUEST, "仓库编码已存在：" + warehouse.getWarehouseCode());
        }
        if (warehouse.getStatus() == null) {
            warehouse.setStatus(1);
        }
        return warehouseRepository.save(warehouse);
    }
}
