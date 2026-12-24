package com.inventory.productsupplier.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductSupplierResponse(
        Long id,
        Long productId,
        Long supplierId,
        BigDecimal purchasePrice,
        boolean active,
        Instant validFrom,
        Instant validUntil
) {}