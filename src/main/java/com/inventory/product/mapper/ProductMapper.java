package com.inventory.product.mapper;

import com.inventory.product.dto.response.ProductResponse;
import com.inventory.product.entity.Product;

public interface ProductMapper {

    ProductResponse productToProductResponse(Product product);
}