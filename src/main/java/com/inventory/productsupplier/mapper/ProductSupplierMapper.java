package com.inventory.productsupplier.mapper;

import com.inventory.productsupplier.dto.response.ProductSupplierResponse;
import com.inventory.productsupplier.entity.ProductSupplier;

public interface ProductSupplierMapper {

    ProductSupplierResponse productSupplierToProductSupplierResponse(ProductSupplier productSupplier);
}