package com.inventory.idempotency.mapper;

import com.inventory.idempotency.api.IdempotencyResponse;
import com.inventory.idempotency.entity.IdempotencyRecord;

public interface IdempotencyMapper {

    IdempotencyResponse idempotencyRecordToIdempotencyResponse(IdempotencyRecord idempotencyRecord);
}