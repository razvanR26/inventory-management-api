package com.inventory.inventory.api;

public interface InventoryStockOperations {

    StockSnapshot getStockSnapshot(Long productId);

    StockSnapshot updateQuantity(Long productId, Long quantityAfter, Long expectedVersion);
}