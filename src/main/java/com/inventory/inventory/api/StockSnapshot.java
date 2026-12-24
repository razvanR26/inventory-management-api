package com.inventory.inventory.api;

public record StockSnapshot(
        Long inventoryId,
        Long quantity,
        Long version
) {}