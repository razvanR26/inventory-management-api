package com.inventory.integration;

import com.inventory.common.crypto.Sha256Hasher;
import com.inventory.common.exception.InvalidStateTransitionException;
import com.inventory.idempotency.service.IdempotencyService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class IdempotencyIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private IdempotencyService idempotencyService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager platformTransactionManager;

    @Autowired
    private Sha256Hasher sha256Hasher;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    public void idempotencyUserIsolation() {
        String userSubHash1 = sha256Hasher.hash("userSub1");
        String userSubHash2 = sha256Hasher.hash("userSub2");
        String idempotencyKeyHash = sha256Hasher.hash(UUID.randomUUID().toString());
        String requestHash = sha256Hasher.hash("test request");
        JsonNode responseBody = objectMapper.valueToTree("test responseBody");
        TransactionTemplate testTransaction = new TransactionTemplate(platformTransactionManager);
        testTransaction.executeWithoutResult(_ -> {
            assertEquals(Optional.empty(), idempotencyService.start(userSubHash1, idempotencyKeyHash, requestHash));
            assertEquals(Optional.empty(), idempotencyService.start(userSubHash2, idempotencyKeyHash, requestHash));
            idempotencyService.complete(userSubHash1, idempotencyKeyHash, 201, responseBody);
            idempotencyService.complete(userSubHash2, idempotencyKeyHash, 201, responseBody);
        });
        List<Map<String, Object>> idempotencyRecords = jdbcTemplate.queryForList(
                "SELECT ir.user_sub_hash, ir.idempotency_key_hash, ir.status, ir.response_status, ir.response_body FROM inventory.idempotency_records ir " +
                        "WHERE ir.idempotency_key_hash = ? ORDER BY ir.id",
                idempotencyKeyHash
        );
        assertEquals(2L, idempotencyRecords.size());
        assertNotEquals(idempotencyRecords.getFirst().get("user_sub_hash"), idempotencyRecords.get(1).get("user_sub_hash"));
        assertEquals("COMPLETED", idempotencyRecords.getFirst().get("status"));
        assertEquals("COMPLETED", idempotencyRecords.get(1).get("status"));
        assertEquals(idempotencyRecords.getFirst().get("response_status"), idempotencyRecords.get(1).get("response_status"));
        assertEquals(idempotencyRecords.getFirst().get("response_body"), idempotencyRecords.get(1).get("response_body"));
    }

    @Test
    public void idempotencyExpiredKeyCanBeReused() {
        String userSubHash = sha256Hasher.hash("userSub");
        String idempotencyKeyHash = sha256Hasher.hash(UUID.randomUUID().toString());
        String requestHash = sha256Hasher.hash("test request");
        JsonNode responseBody = objectMapper.valueToTree("test responseBody");
        TransactionTemplate testTransaction1 = new TransactionTemplate(platformTransactionManager);
        testTransaction1.executeWithoutResult(_ -> {
            assertEquals(Optional.empty(), idempotencyService.start(userSubHash, idempotencyKeyHash, requestHash));
            idempotencyService.complete(userSubHash, idempotencyKeyHash, 201, responseBody);
            int recordExists = Objects.requireNonNull(jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM inventory.idempotency_records WHERE user_sub_hash = ? AND idempotency_key_hash = ?",
                    Integer.class,
                    userSubHash, idempotencyKeyHash
            ));
            assertEquals(1, recordExists);
            jdbcTemplate.update("UPDATE inventory.idempotency_records SET expires_at = clock_timestamp() WHERE user_sub_hash = ? AND idempotency_key_hash = ?",
                    userSubHash, idempotencyKeyHash);
        });
        TransactionTemplate testTransaction2 = new TransactionTemplate(platformTransactionManager);
        testTransaction2.executeWithoutResult(_ -> {
            assertEquals(Optional.empty(), idempotencyService.start(userSubHash, idempotencyKeyHash, requestHash));
            int recordExists = Objects.requireNonNull(jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM inventory.idempotency_records WHERE user_sub_hash = ? AND idempotency_key_hash = ?",
                    Integer.class,
                    userSubHash, idempotencyKeyHash
            ));
            assertEquals(1, recordExists);
            String currentRecordStatus = jdbcTemplate.queryForObject(
                    "SELECT status FROM inventory.idempotency_records WHERE user_sub_hash = ? AND idempotency_key_hash = ?",
                    String.class,
                    userSubHash, idempotencyKeyHash
            );
            assertEquals("IN_PROGRESS", currentRecordStatus);
            idempotencyService.complete(userSubHash, idempotencyKeyHash, 201, responseBody);
        });
    }

    @Test
    public void deleteAllExpiredCompletedRecords() {
        String userSubHash = sha256Hasher.hash("userSub");
        String idempotencyKeyHash1 = sha256Hasher.hash(UUID.randomUUID().toString());
        String idempotencyKeyHash2 = sha256Hasher.hash(UUID.randomUUID().toString());
        String idempotencyKeyHash3 = sha256Hasher.hash(UUID.randomUUID().toString());
        String requestHash = sha256Hasher.hash("test request");
        JsonNode responseBody = objectMapper.valueToTree("test responseBody");
        TransactionTemplate testTransaction1 = new TransactionTemplate(platformTransactionManager);
        testTransaction1.executeWithoutResult(_ -> {
            assertEquals(Optional.empty(), idempotencyService.start(userSubHash, idempotencyKeyHash1, requestHash));
            idempotencyService.complete(userSubHash, idempotencyKeyHash1, 201, responseBody);
            jdbcTemplate.update("UPDATE inventory.idempotency_records SET expires_at = clock_timestamp() WHERE user_sub_hash = ? AND idempotency_key_hash = ?",
                    userSubHash, idempotencyKeyHash1);
            assertEquals(Optional.empty(), idempotencyService.start(userSubHash, idempotencyKeyHash2, requestHash));
            idempotencyService.complete(userSubHash, idempotencyKeyHash2, 201, responseBody);
            assertEquals(Optional.empty(), idempotencyService.start(userSubHash, idempotencyKeyHash3, requestHash));
            jdbcTemplate.update("UPDATE inventory.idempotency_records SET expires_at = clock_timestamp() WHERE user_sub_hash = ? AND idempotency_key_hash = ?",
                    userSubHash, idempotencyKeyHash3);
            int firstRecord = Objects.requireNonNull(jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM inventory.idempotency_records WHERE user_sub_hash = ? AND idempotency_key_hash = ?",
                    Integer.class,
                    userSubHash, idempotencyKeyHash1
            ));
            int secondRecord = Objects.requireNonNull(jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM inventory.idempotency_records WHERE user_sub_hash = ? AND idempotency_key_hash = ?",
                    Integer.class,
                    userSubHash, idempotencyKeyHash2
            ));
            String thirdRecord = Objects.requireNonNull(jdbcTemplate.queryForObject(
                    "SELECT status FROM inventory.idempotency_records WHERE user_sub_hash = ? AND idempotency_key_hash = ?",
                    String.class,
                    userSubHash, idempotencyKeyHash3
            ));
            assertEquals(1, firstRecord);
            assertEquals(1, secondRecord);
            assertEquals("IN_PROGRESS", thirdRecord);
        });
        idempotencyService.deleteAllExpiredCompletedRecords();
        int firstRecordAfterDelete = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM inventory.idempotency_records WHERE user_sub_hash = ? AND idempotency_key_hash = ?",
                Integer.class,
                userSubHash, idempotencyKeyHash1
        ));
        int secondRecordAfterDelete = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM inventory.idempotency_records WHERE user_sub_hash = ? AND idempotency_key_hash = ?",
                Integer.class,
                userSubHash, idempotencyKeyHash2
        ));
        int thirdRecordAfterDelete = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM inventory.idempotency_records WHERE user_sub_hash = ? AND idempotency_key_hash = ?",
                Integer.class,
                userSubHash, idempotencyKeyHash3
        ));
        assertEquals(0, firstRecordAfterDelete);
        assertEquals(1, secondRecordAfterDelete);
        assertEquals(1, thirdRecordAfterDelete);
    }

    @Test
    public void idempotencyInProgressOperationRejectsDuplicateRequest() {
        String userSubHash = sha256Hasher.hash("userSub");
        String idempotencyKeyHash = sha256Hasher.hash(UUID.randomUUID().toString());
        String requestHash = sha256Hasher.hash("test request");
        TransactionTemplate testTransaction1 = new TransactionTemplate(platformTransactionManager);
        testTransaction1.executeWithoutResult(_ ->
                assertEquals(Optional.empty(), idempotencyService.start(userSubHash, idempotencyKeyHash, requestHash)));
        TransactionTemplate testTransaction2 = new TransactionTemplate(platformTransactionManager);
        assertThrows(InvalidStateTransitionException.class, () -> testTransaction2.executeWithoutResult(_ ->
                idempotencyService.start(userSubHash, idempotencyKeyHash, requestHash)));
        String record = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT status FROM inventory.idempotency_records WHERE user_sub_hash = ? AND idempotency_key_hash = ?",
                String.class,
                userSubHash, idempotencyKeyHash
        ));
        int recordNumber = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM inventory.idempotency_records WHERE user_sub_hash = ? AND idempotency_key_hash = ?",
                Integer.class,
                userSubHash, idempotencyKeyHash
        ));
        assertEquals("IN_PROGRESS", record);
        assertEquals(1, recordNumber);
    }

    @Test
    public void databaseRejectsDeletionOfInProgressRecord() {
        String userSubHash = sha256Hasher.hash("userSub");
        String idempotencyKeyHash = sha256Hasher.hash(UUID.randomUUID().toString());
        String requestHash = sha256Hasher.hash("test request");
        TransactionTemplate testTransaction1 = new TransactionTemplate(platformTransactionManager);
        testTransaction1.executeWithoutResult(_ ->
                assertEquals(Optional.empty(), idempotencyService.start(userSubHash, idempotencyKeyHash, requestHash)));
        assertThrows(DataAccessException.class, () -> jdbcTemplate.update(
                "DELETE FROM inventory.idempotency_records WHERE user_sub_hash = ? AND idempotency_key_hash = ? AND request_hash = ?",
                userSubHash, idempotencyKeyHash, requestHash));
        String inProgressRecord = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT status FROM inventory.idempotency_records WHERE user_sub_hash = ? AND idempotency_key_hash = ? AND request_hash = ?",
                String.class,
                userSubHash, idempotencyKeyHash, requestHash
        ));
        assertEquals("IN_PROGRESS", inProgressRecord);
    }
}