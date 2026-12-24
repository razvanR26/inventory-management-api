package com.inventory.supplier.mapper;

import com.inventory.supplier.dto.response.SupplierResponse;
import com.inventory.supplier.entity.Supplier;
import org.springframework.stereotype.Component;

@Component
public class SupplierMapperImpl implements SupplierMapper{
    @Override
    public SupplierResponse supplierToSupplierResponse(Supplier supplier) {
        return new SupplierResponse(
                supplier.getId(),
                supplier.getName(),
                supplier.getEmail(),
                supplier.getAddress(),
                supplier.getTelephone(),
                supplier.isActive(),
                supplier.getCreatedAt());
    }
}