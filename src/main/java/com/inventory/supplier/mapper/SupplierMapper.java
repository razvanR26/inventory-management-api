package com.inventory.supplier.mapper;

import com.inventory.supplier.dto.response.SupplierResponse;
import com.inventory.supplier.entity.Supplier;

public interface SupplierMapper {

    SupplierResponse supplierToSupplierResponse(Supplier supplier);
}