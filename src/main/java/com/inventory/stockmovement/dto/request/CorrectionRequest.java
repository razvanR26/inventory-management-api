package com.inventory.stockmovement.dto.request;

import jakarta.validation.constraints.*;

public record CorrectionRequest(
      @NotNull
      @Min(0)
      @Max(1000000)
      Long quantity,
      @NotBlank
      @Size(min = 5, max = 500)
      String reason
) {
    public CorrectionRequest {
        if(reason != null) {
            reason = reason.strip();
        }
    }
}