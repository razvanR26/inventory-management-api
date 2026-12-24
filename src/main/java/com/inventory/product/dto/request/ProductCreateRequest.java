package com.inventory.product.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.Locale;

public record ProductCreateRequest(
        @NotBlank
        @Size(min = 3, max = 30)
        String sku,
        @NotBlank
        @Size(min = 3, max = 100)
        String name,
        @Size(max = 500)
        String description,
        @Schema(implementation = BigDecimal.class,
                minimum = "0.01",
                maximum = "9999999999.99",
                multipleOf = 0.01)
        @NotNull
        @DecimalMin(value = "0", inclusive = false)
        @Digits(integer = 10, fraction = 2)
        BigDecimal price,
        @PositiveOrZero
        Long minStock,
        @NotNull
        @Positive
        Long categoryId,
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
) {
    public ProductCreateRequest {
        if(sku != null) {
            sku = sku.strip();
            sku = sku.toUpperCase(Locale.ROOT);
        }
        if(name != null) {
            name = name.strip();
        }
        if(description != null) {
            description = description.strip();
            if(description.isBlank()) {
                description = null;
            }
        }
        if(minStock == null) {
            minStock = 0L;
        }
    }
}