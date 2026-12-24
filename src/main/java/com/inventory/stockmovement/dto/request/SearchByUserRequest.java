package com.inventory.stockmovement.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SearchByUserRequest(
        @Schema(description = "User subject identifier. Must not be blank",
                minLength = 1,
                maxLength = 255)
        @NotBlank
        @Size(min = 1, max = 255)
        String createdBySub
) {}