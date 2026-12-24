package com.inventory.idempotency.api;

import tools.jackson.databind.JsonNode;

import java.util.Optional;

public interface IdempotencyOperations {

    Optional<IdempotencyResponse> start(String userSubHash, String idempotencyKeyHash, String requestHash);

    void complete(String userSubHash, String idempotencyKeyHash, int responseStatus, JsonNode responseBody);
}