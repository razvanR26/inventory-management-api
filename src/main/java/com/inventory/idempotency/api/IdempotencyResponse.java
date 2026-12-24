package com.inventory.idempotency.api;

import tools.jackson.databind.JsonNode;

public record IdempotencyResponse(
        int responseStatus,
        JsonNode responseBody
) {}