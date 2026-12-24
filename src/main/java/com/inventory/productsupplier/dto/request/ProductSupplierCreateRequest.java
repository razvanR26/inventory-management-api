package com.inventory.productsupplier.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record ProductSupplierCreateRequest(
        @NotNull
        @Positive
        Long supplierId,
        @Schema(implementation = BigDecimal.class,
                minimum = "0.01",
                maximum = "9999999999.99",
                multipleOf = 0.01)
        @NotNull
        @DecimalMin(value = "0", inclusive = false)
        @Digits(integer = 10, fraction = 2)
        BigDecimal purchasePrice
) {}