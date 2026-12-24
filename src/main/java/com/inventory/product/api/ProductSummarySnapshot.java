package com.inventory.product.api;

public record ProductSummarySnapshot(
        Long productId,
        Long minStock,
        boolean active
) {}