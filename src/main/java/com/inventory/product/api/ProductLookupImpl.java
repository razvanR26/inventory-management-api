package com.inventory.product.api;

import com.inventory.common.exception.ResourceNotFoundException;
import com.inventory.product.repository.ProductRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

@Component
public class ProductLookupImpl implements ProductLookup {

    private final ProductRepository productRepository;

    public ProductLookupImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean productExists(Long productId) {
        return productRepository.existsById(productId);
    }

    @Override
    @Transactional(readOnly = true)
    public Long findMinStockByProductId(Long productId) {
        return productRepository.findMinStockByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("A product with that id does not exist"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductSummarySnapshot> findProductSummaries(Collection<Long> productIds) {
        if(productIds.isEmpty()) {
            return List.of();
        }
        return productRepository.findProductSummaries(productIds);
    }

    @Override
    @Transactional(readOnly = true)
    public long countActiveProducts() {
        return productRepository.countByActiveTrue();
    }
}