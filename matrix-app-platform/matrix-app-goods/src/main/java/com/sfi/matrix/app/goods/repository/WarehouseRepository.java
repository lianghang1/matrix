package com.sfi.matrix.app.goods.repository;

import com.sfi.matrix.app.goods.entity.Warehouse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 仓库 Repository。
 *
 * @author lianghang
 */
@Repository
public interface WarehouseRepository extends JpaRepository<Warehouse, Long>, JpaSpecificationExecutor<Warehouse> {

    Optional<Warehouse> findByWarehouseCode(String warehouseCode);
}
