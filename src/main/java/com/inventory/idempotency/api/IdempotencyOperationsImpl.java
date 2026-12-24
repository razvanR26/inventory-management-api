package com.inventory.idempotency.api;

import com.inventory.idempotency.service.IdempotencyService;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.util.Optional;

@Component
public class IdempotencyOperationsImpl implements IdempotencyOperations{

    private final IdempotencyService idempotencyService;

    public IdempotencyOperationsImpl(IdempotencyService idempotencyService) {
        this.idempotencyService = idempotencyService;
    }

    @Override
    public Optional<IdempotencyResponse> start(String userSubHash, String idempotencyKeyHash, String requestHash) {
        return idempotencyService.start(userSubHash, idempotencyKeyHash, requestHash);
    }

    @Override
    public void complete(String userSubHash, String idempotencyKeyHash, int responseStatus, JsonNode responseBody) {
        idempotencyService.complete(userSubHash, idempotencyKeyHash, responseStatus, responseBody);
    }
}