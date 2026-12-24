package com.inventory.productsupplier.mapper;

import com.inventory.productsupplier.dto.response.ProductSupplierResponse;
import com.inventory.productsupplier.entity.ProductSupplier;
import org.springframework.stereotype.Component;

@Component
public class ProductSupplierMapperImpl implements ProductSupplierMapper {

    @Override
    public ProductSupplierResponse productSupplierToProductSupplierResponse(ProductSupplier productSupplier) {
        return new ProductSupplierResponse(
                productSupplier.getId(),
                productSupplier.getProductId(),
                productSupplier.getSupplierId(),
                productSupplier.getPurchasePrice(),
                productSupplier.isActive(),
                productSupplier.getValidFrom(),
                productSupplier.getValidUntil());
    }
}