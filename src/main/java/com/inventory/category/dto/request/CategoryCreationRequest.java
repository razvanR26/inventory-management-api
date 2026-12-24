package com.inventory.category.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryCreationRequest(
        @NotBlank
        @Size(min = 3, max = 60)
        String name,
        @Size(max = 250)
        String description
) {
        public CategoryCreationRequest {
                if(name != null) {
                        name = name.strip();
                }
                if(description != null) {
                        description = description.strip();
                        if(description.isBlank()) {
                                description = null;
                        }
                }
        }
}