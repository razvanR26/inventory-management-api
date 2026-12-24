package com.inventory.stockmovement.dto.response;

import com.inventory.stockmovement.enums.StockMovementType;

import java.time.Instant;

public record StockMovementResponse(
        Long id,
        Long productId,
        Long inventoryVersion,
        StockMovementType type,
        Long quantityBefore,
        Long quantityAfter,
        Long quantityChanged,
        String reason,
        Instant createdAt,
        Long correctionOfId
) {}