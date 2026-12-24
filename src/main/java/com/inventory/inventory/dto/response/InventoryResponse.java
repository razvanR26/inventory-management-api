package com.inventory.inventory.dto.response;

import com.inventory.inventory.enums.StockStatus;

import java.time.Instant;

public record InventoryResponse(
        Long id,
        Long productId,
        Long quantity,
        Long version,
        Instant updatedAt,
        StockStatus stockStatus
) {}