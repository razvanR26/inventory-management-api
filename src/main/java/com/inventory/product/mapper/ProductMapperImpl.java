package com.inventory.product.mapper;

import com.inventory.product.dto.response.ProductResponse;
import com.inventory.product.entity.Product;
import org.springframework.stereotype.Component;

@Component
public class ProductMapperImpl implements ProductMapper{

    @Override
    public ProductResponse productToProductResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getMinStock(),
                product.isActive(),
                product.getCreatedAt(),
                product.getCategoryId());
    }
}