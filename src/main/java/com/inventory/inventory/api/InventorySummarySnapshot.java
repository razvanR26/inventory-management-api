package com.inventory.inventory.api;

public record InventorySummarySnapshot(
        long outOfStockProducts,
        long lowStockProducts,
        long inStockProducts,
        long totalAvailableQuantity
) {}