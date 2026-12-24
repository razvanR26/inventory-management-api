package com.inventory.product.api;

import java.util.Collection;
import java.util.List;

public interface ProductLookup {

    boolean productExists(Long productId);

    Long findMinStockByProductId(Long productId);

    List<ProductSummarySnapshot> findProductSummaries(Collection<Long> productIds);

    long countActiveProducts();
}