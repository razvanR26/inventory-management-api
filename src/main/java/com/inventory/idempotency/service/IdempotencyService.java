package com.inventory.idempotency.service;

import com.inventory.common.exception.InvalidStateTransitionException;
import com.inventory.common.exception.UnprocessableContentException;
import com.inventory.idempotency.api.IdempotencyResponse;
import com.inventory.idempotency.entity.IdempotencyRecord;
import com.inventory.idempotency.enums.IdempotencyStatus;
import com.inventory.idempotency.mapper.IdempotencyMapper;
import com.inventory.idempotency.repository.IdempotencyRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

import java.util.Optional;

@Service
public class IdempotencyService {

    private final IdempotencyRepository idempotencyRepository;
    private final IdempotencyMapper idempotencyMapper;

    public IdempotencyService(IdempotencyRepository idempotencyRepository, IdempotencyMapper idempotencyMapper) {
        this.idempotencyRepository = idempotencyRepository;
        this.idempotencyMapper = idempotencyMapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<IdempotencyResponse> start(String userSubHash, String idempotencyKeyHash, String requestHash) {
        int insertResponse;
        Optional<IdempotencyRecord> existingIdempotencyRecord;
        IdempotencyRecord idempotencyRecord;
        existingIdempotencyRecord = idempotencyRepository.lockExistingIdempotencyRecord(userSubHash, idempotencyKeyHash);
        if(existingIdempotencyRecord.isPresent()) {
            idempotencyRecord = existingIdempotencyRecord.get();
            if(idempotencyRepository.deleteExpiredCompletedRecordIfExists(userSubHash, idempotencyKeyHash) == 0) {
                if(!idempotencyRecord.getRequestHash().equals(requestHash)) {
                    throw new UnprocessableContentException("Cannot use an already used idempotency key with a different request");
                }
                if(idempotencyRecord.getStatus() == IdempotencyStatus.IN_PROGRESS) {
                    throw new InvalidStateTransitionException("An IN_PROGRESS record should not have been persisted");
                }
                return Optional.of(idempotencyMapper.idempotencyRecordToIdempotencyResponse(idempotencyRecord));
            }
        }
        insertResponse = idempotencyRepository.insertIdempotencyRecordIfPossible(userSubHash, idempotencyKeyHash, requestHash);
        if(insertResponse == 1) {
            return Optional.empty();
        }
        idempotencyRecord = idempotencyRepository.lockExistingIdempotencyRecord(userSubHash, idempotencyKeyHash)
                .orElseThrow(() -> new IllegalStateException("Idempotency record not found after insert conflict"));
        if(!idempotencyRecord.getRequestHash().equals(requestHash)) {
            throw new UnprocessableContentException("Cannot use an already used idempotency key with a different request");
        }
        if(idempotencyRecord.getStatus() == IdempotencyStatus.IN_PROGRESS) {
            throw new InvalidStateTransitionException("An IN_PROGRESS record should not have been persisted");
        }
        return Optional.of(idempotencyMapper.idempotencyRecordToIdempotencyResponse(idempotencyRecord));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void complete(String userSubHash, String idempotencyKeyHash, int responseStatus, JsonNode responseBody) {
        IdempotencyRecord idempotencyRecord = idempotencyRepository.findByUserSubHashAndIdempotencyKeyHash(userSubHash, idempotencyKeyHash)
                .orElseThrow(() -> new IllegalStateException("Idempotency record not found during completion"));
        idempotencyRecord.complete(responseStatus, responseBody);
    }

    @Scheduled(fixedDelay = 3_600_000L)
    @Transactional
    public void deleteAllExpiredCompletedRecords() {
        idempotencyRepository.deleteAllExpiredCompletedRecords();
    }
}