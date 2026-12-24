package com.inventory.idempotency.mapper;

import com.inventory.idempotency.api.IdempotencyResponse;
import com.inventory.idempotency.entity.IdempotencyRecord;
import org.springframework.stereotype.Component;

@Component
public class IdempotencyMapperImpl implements IdempotencyMapper {

    @Override
    public IdempotencyResponse idempotencyRecordToIdempotencyResponse(IdempotencyRecord idempotencyRecord) {
        return new IdempotencyResponse(
                idempotencyRecord.getResponseStatus(),
                idempotencyRecord.getResponseBody());
    }
}