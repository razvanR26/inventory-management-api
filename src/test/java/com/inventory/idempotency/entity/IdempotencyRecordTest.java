package com.inventory.idempotency.entity;

import com.inventory.common.exception.InvalidStateTransitionException;
import com.inventory.idempotency.enums.IdempotencyStatus;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class IdempotencyRecordTest {

    private final String userSubHash = "user-sub-hash";
    private final String idempotencyKeyHash = "idempotency-key-hash";
    private final String requestHash = "request-hash";
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    public void statusAfterCreation() {
        IdempotencyRecord idempotencyRecord = new IdempotencyRecord(userSubHash, idempotencyKeyHash, requestHash);
        assertEquals(IdempotencyStatus.IN_PROGRESS, idempotencyRecord.getStatus());
    }

    @Test
    public void completeEntityMethod() {
        IdempotencyRecord idempotencyRecord = new IdempotencyRecord(userSubHash, idempotencyKeyHash, requestHash);
        ObjectNode jsonNode = objectMapper.createObjectNode();
        jsonNode.put("message", "test");
        idempotencyRecord.complete(201, jsonNode);
        assertEquals(IdempotencyStatus.COMPLETED, idempotencyRecord.getStatus());
        assertEquals(201, idempotencyRecord.getResponseStatus());
        assertEquals(jsonNode, idempotencyRecord.getResponseBody());
    }

    @Test
    public void cannotCompleteAnAlreadyCompletedRecord() {
        IdempotencyRecord idempotencyRecord = new IdempotencyRecord(userSubHash, idempotencyKeyHash, requestHash);
        ObjectNode jsonNode = objectMapper.createObjectNode();
        jsonNode.put("message", "test");
        ObjectNode jsonNode1 = objectMapper.createObjectNode();
        jsonNode1.put("message", "different");
        idempotencyRecord.complete(201, jsonNode);
        assertThrows(InvalidStateTransitionException.class, () -> idempotencyRecord.complete(200, jsonNode1));
        assertEquals(IdempotencyStatus.COMPLETED, idempotencyRecord.getStatus());
        assertEquals(201, idempotencyRecord.getResponseStatus());
        assertEquals(jsonNode, idempotencyRecord.getResponseBody());
    }

    @Test
    public void invalidHigherLimitResponseStatus() {
        IdempotencyRecord idempotencyRecord = new IdempotencyRecord(userSubHash, idempotencyKeyHash, requestHash);
        ObjectNode jsonNode = objectMapper.createObjectNode();
        jsonNode.put("message", "test");
        assertThrows(IllegalArgumentException.class, () -> idempotencyRecord.complete(999, jsonNode));
        assertEquals(IdempotencyStatus.IN_PROGRESS, idempotencyRecord.getStatus());
    }

    @Test
    public void invalidLowerLimitResponseStatus() {
        IdempotencyRecord idempotencyRecord = new IdempotencyRecord(userSubHash, idempotencyKeyHash, requestHash);
        ObjectNode jsonNode = objectMapper.createObjectNode();
        jsonNode.put("message", "test");
        assertThrows(IllegalArgumentException.class, () -> idempotencyRecord.complete(99, jsonNode));
        assertEquals(IdempotencyStatus.IN_PROGRESS, idempotencyRecord.getStatus());
    }

    @Test
    public void nullResponseBody() {
        IdempotencyRecord idempotencyRecord = new IdempotencyRecord(userSubHash, idempotencyKeyHash, requestHash);
        assertThrows(IllegalArgumentException.class, () -> idempotencyRecord.complete(201, null));
        assertEquals(IdempotencyStatus.IN_PROGRESS, idempotencyRecord.getStatus());
    }
}