package com.inventory.supplier.dto.response;

import java.time.Instant;

public record SupplierResponse(
        Long id,
        String name,
        String email,
        String address,
        String telephone,
        boolean active,
        Instant createdAt
) {}