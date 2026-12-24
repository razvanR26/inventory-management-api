package com.inventory.stockmovement.dto.request;

import com.inventory.stockmovement.enums.StockMovementType;
import jakarta.validation.constraints.*;

public record StockMovementRequest(
        @NotNull
        @Positive
        Long productId,
        @NotNull
        StockMovementType type,
        @NotNull
        @Min(0)
        @Max(1000000)
        Long quantity,
        @NotBlank
        @Size(min = 5, max = 500)
        String reason
) {
    public StockMovementRequest {
        if(reason != null) {
            reason = reason.strip();
        }
    }
}