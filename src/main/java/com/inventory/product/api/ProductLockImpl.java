package com.inventory.product.api;

import com.inventory.common.exception.ResourceNotFoundException;
import com.inventory.product.entity.Product;
import com.inventory.product.repository.ProductRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ProductLockImpl implements ProductLock {

    private final ProductRepository productRepository;

    public ProductLockImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public ProductLockSnapshot lockProductForUpdate(Long productId) {
        Product existingProduct = productRepository.findByIdAndLock(productId)
                .orElseThrow(() -> new ResourceNotFoundException("A product with that id does not exist"));
        return new ProductLockSnapshot(existingProduct.isActive());
    }
}