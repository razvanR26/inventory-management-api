package com.inventory.idempotency.service;

import com.inventory.common.exception.InvalidStateTransitionException;
import com.inventory.common.exception.UnprocessableContentException;
import com.inventory.idempotency.api.IdempotencyResponse;
import com.inventory.idempotency.entity.IdempotencyRecord;
import com.inventory.idempotency.enums.IdempotencyStatus;
import com.inventory.idempotency.mapper.IdempotencyMapper;
import com.inventory.idempotency.repository.IdempotencyRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class IdempotencyServiceTest {

    @Mock
    private IdempotencyRepository idempotencyRepository;

    @Mock
    private IdempotencyMapper idempotencyMapper;

    @InjectMocks
    private IdempotencyService idempotencyService;

    private final String userSubHash = "user-sub-hash";
    private final String idempotencyKeyHash = "idempotency-key-hash";
    private final String requestHash = "request-hash";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    public void firstUseOfKey() {
        when(idempotencyRepository.lockExistingIdempotencyRecord(userSubHash, idempotencyKeyHash)).thenReturn(Optional.empty());
        when(idempotencyRepository.insertIdempotencyRecordIfPossible(userSubHash, idempotencyKeyHash, requestHash)).thenReturn(1);
        Optional<IdempotencyResponse> optional = idempotencyService.start(userSubHash, idempotencyKeyHash, requestHash);
        assertTrue(optional.isEmpty());
        verify(idempotencyRepository).insertIdempotencyRecordIfPossible(userSubHash, idempotencyKeyHash, requestHash);
    }

    @Test
    public void reuseOfSameKeyAndSamePayload() {
        IdempotencyRecord idempotencyRecord = new IdempotencyRecord(userSubHash, idempotencyKeyHash, requestHash);
        ObjectNode jsonNode = objectMapper.createObjectNode();
        jsonNode.put("message", "test");
        idempotencyRecord.complete(201, jsonNode);
        when(idempotencyRepository.lockExistingIdempotencyRecord(userSubHash, idempotencyKeyHash)).thenReturn(Optional.of(idempotencyRecord));
        when(idempotencyRepository.deleteExpiredCompletedRecordIfExists(userSubHash, idempotencyKeyHash)).thenReturn(0);
        when(idempotencyMapper.idempotencyRecordToIdempotencyResponse(idempotencyRecord)).thenReturn(new IdempotencyResponse(201, jsonNode));
        Optional<IdempotencyResponse> optional = idempotencyService.start(userSubHash, idempotencyKeyHash, requestHash);
        assertTrue(optional.isPresent());
        assertEquals(201, optional.get().responseStatus());
        assertEquals(jsonNode, optional.get().responseBody());
        verify(idempotencyRepository, never()).insertIdempotencyRecordIfPossible(anyString(), anyString(), anyString());
    }

    @Test
    public void reuseOfSameKeyButDifferentPayload() {
        IdempotencyRecord idempotencyRecord = new IdempotencyRecord(userSubHash, idempotencyKeyHash, requestHash);
        ObjectNode jsonNode = objectMapper.createObjectNode();
        jsonNode.put("message", "test");
        idempotencyRecord.complete(201, jsonNode);
        when(idempotencyRepository.lockExistingIdempotencyRecord(userSubHash, idempotencyKeyHash)).thenReturn(Optional.of(idempotencyRecord));
        when(idempotencyRepository.deleteExpiredCompletedRecordIfExists(userSubHash, idempotencyKeyHash)).thenReturn(0);
        assertThrows(UnprocessableContentException.class, () -> idempotencyService.start(userSubHash, idempotencyKeyHash, "differentHash"));
        verify(idempotencyRepository, never()).insertIdempotencyRecordIfPossible(anyString(), anyString(), anyString());
    }

    @Test
    public void persistedInProgressRecord() {
        IdempotencyRecord idempotencyRecord = new IdempotencyRecord(userSubHash, idempotencyKeyHash, requestHash);
        when(idempotencyRepository.lockExistingIdempotencyRecord(userSubHash, idempotencyKeyHash)).thenReturn(Optional.of(idempotencyRecord));
        when(idempotencyRepository.deleteExpiredCompletedRecordIfExists(userSubHash, idempotencyKeyHash)).thenReturn(0);
        assertThrows(InvalidStateTransitionException.class, () -> idempotencyService.start(userSubHash, idempotencyKeyHash, requestHash));
        verify(idempotencyRepository, never()).insertIdempotencyRecordIfPossible(anyString(), anyString(), anyString());
        verifyNoInteractions(idempotencyMapper);
    }

    @Test
    public void insertConflictFoundCompletedRecord() {
        IdempotencyRecord idempotencyRecord = new IdempotencyRecord(userSubHash, idempotencyKeyHash, requestHash);
        ObjectNode jsonNode = objectMapper.createObjectNode();
        jsonNode.put("message", "test");
        idempotencyRecord.complete(201, jsonNode);
        when(idempotencyRepository.lockExistingIdempotencyRecord(userSubHash, idempotencyKeyHash)).thenReturn(Optional.empty()).thenReturn(Optional.of(idempotencyRecord));
        when(idempotencyRepository.insertIdempotencyRecordIfPossible(userSubHash, idempotencyKeyHash, requestHash)).thenReturn(0);
        when(idempotencyMapper.idempotencyRecordToIdempotencyResponse(idempotencyRecord)).thenReturn(new IdempotencyResponse(201, jsonNode));
        Optional<IdempotencyResponse> optional = idempotencyService.start(userSubHash, idempotencyKeyHash, requestHash);
        assertTrue(optional.isPresent());
        assertEquals(idempotencyRecord.getResponseStatus(), optional.get().responseStatus());
        assertEquals(idempotencyRecord.getResponseBody(), optional.get().responseBody());
        verify(idempotencyRepository, times(2)).lockExistingIdempotencyRecord(userSubHash, idempotencyKeyHash);
        verify(idempotencyRepository, times(1)).insertIdempotencyRecordIfPossible(userSubHash, idempotencyKeyHash, requestHash);
    }

    @Test
    public void insertConflictFoundDifferentRequestHashRecord() {
        when(idempotencyRepository.lockExistingIdempotencyRecord(userSubHash, idempotencyKeyHash)).thenReturn(Optional.empty())
                .thenReturn(Optional.of(new IdempotencyRecord(userSubHash, idempotencyKeyHash, "differentHash")));
        when(idempotencyRepository.insertIdempotencyRecordIfPossible(userSubHash, idempotencyKeyHash, requestHash)).thenReturn(0);
        assertThrows(UnprocessableContentException.class, () -> idempotencyService.start(userSubHash, idempotencyKeyHash, requestHash));
        verify(idempotencyRepository, times(2)).lockExistingIdempotencyRecord(userSubHash, idempotencyKeyHash);
        verify(idempotencyRepository, times(1)).insertIdempotencyRecordIfPossible(userSubHash, idempotencyKeyHash, requestHash);
        verifyNoInteractions(idempotencyMapper);
    }

    @Test
    public void insertConflictFoundInProgressRecord() {
        IdempotencyRecord idempotencyRecord = new IdempotencyRecord(userSubHash, idempotencyKeyHash, requestHash);
        when(idempotencyRepository.lockExistingIdempotencyRecord(userSubHash, idempotencyKeyHash)).thenReturn(Optional.empty())
                .thenReturn(Optional.of(idempotencyRecord));
        when(idempotencyRepository.insertIdempotencyRecordIfPossible(userSubHash, idempotencyKeyHash, requestHash)).thenReturn(0);
        assertThrows(InvalidStateTransitionException.class, () -> idempotencyService.start(userSubHash, idempotencyKeyHash, requestHash));
        verify(idempotencyRepository, times(2)).lockExistingIdempotencyRecord(userSubHash, idempotencyKeyHash);
        verify(idempotencyRepository, times(1)).insertIdempotencyRecordIfPossible(userSubHash, idempotencyKeyHash, requestHash);
        verifyNoInteractions(idempotencyMapper);
    }

    @Test
    public void reuseKeyAfterExpiration() {
        IdempotencyRecord idempotencyRecord = new IdempotencyRecord(userSubHash, idempotencyKeyHash, requestHash);
        ObjectNode jsonNode = objectMapper.createObjectNode();
        jsonNode.put("message", "test");
        idempotencyRecord.complete(201, jsonNode);
        when(idempotencyRepository.lockExistingIdempotencyRecord(userSubHash, idempotencyKeyHash)).thenReturn(Optional.of(idempotencyRecord));
        when(idempotencyRepository.deleteExpiredCompletedRecordIfExists(userSubHash, idempotencyKeyHash)).thenReturn(1);
        when(idempotencyRepository.insertIdempotencyRecordIfPossible(userSubHash, idempotencyKeyHash, requestHash)).thenReturn(1);
        Optional<IdempotencyResponse> optional = idempotencyService.start(userSubHash, idempotencyKeyHash, requestHash);
        assertTrue(optional.isEmpty());
        verify(idempotencyRepository, times(1)).insertIdempotencyRecordIfPossible(userSubHash, idempotencyKeyHash, requestHash);
        verify(idempotencyRepository, times(1)).lockExistingIdempotencyRecord(userSubHash, idempotencyKeyHash);
        verify(idempotencyRepository, times(1)).deleteExpiredCompletedRecordIfExists(userSubHash, idempotencyKeyHash);
    }

    @Test
    public void recordExistsForComplete() {
        IdempotencyRecord idempotencyRecord = new IdempotencyRecord(userSubHash, idempotencyKeyHash, requestHash);
        ObjectNode jsonNode = objectMapper.createObjectNode();
        jsonNode.put("message", "test");
        when(idempotencyRepository.findByUserSubHashAndIdempotencyKeyHash(userSubHash, idempotencyKeyHash)).thenReturn(Optional.of(idempotencyRecord));
        idempotencyService.complete(userSubHash, idempotencyKeyHash, 201, jsonNode);
        assertEquals(IdempotencyStatus.COMPLETED, idempotencyRecord.getStatus());
        assertEquals(201, idempotencyRecord.getResponseStatus());
        assertEquals(jsonNode, idempotencyRecord.getResponseBody());
    }

    @Test
    public void recordDoesNotExistForComplete() {
        ObjectNode jsonNode = objectMapper.createObjectNode();
        jsonNode.put("message", "test");
        when(idempotencyRepository.findByUserSubHashAndIdempotencyKeyHash(userSubHash, idempotencyKeyHash)).thenReturn(Optional.empty());
        assertThrows(IllegalStateException.class, () -> idempotencyService.complete(userSubHash, idempotencyKeyHash, 201, jsonNode));
    }
}