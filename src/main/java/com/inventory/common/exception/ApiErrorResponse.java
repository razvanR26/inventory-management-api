package com.inventory.common.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ApiErrorResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        Instant timestamp,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        int status,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        String error,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        String message,

        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        String path,

        @JsonInclude(JsonInclude.Include.NON_NULL)
        Map<String, List<String>> fieldErrors
) {}