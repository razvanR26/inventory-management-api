package com.inventory.idempotency.repository;

import com.inventory.idempotency.entity.IdempotencyRecord;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface IdempotencyRepository extends JpaRepository<IdempotencyRecord, Long> {

    Optional<IdempotencyRecord> findByUserSubHashAndIdempotencyKeyHash(String userSubHash, String idempotencyKeyHash);

    @Modifying
    @Query(nativeQuery = true, value = "INSERT INTO inventory.idempotency_records(user_sub_hash, idempotency_key_hash, request_hash, status) " +
            "VALUES(:userSubHash, :idempotencyKeyHash, :requestHash, 'IN_PROGRESS') ON CONFLICT(user_sub_hash, idempotency_key_hash) DO NOTHING")
    int insertIdempotencyRecordIfPossible(@Param("userSubHash") String userSubHash, @Param("idempotencyKeyHash") String idempotencyKeyHash, @Param("requestHash") String requestHash);

    @Modifying
    @Query(nativeQuery = true, value = "DELETE FROM inventory.idempotency_records WHERE user_sub_hash = :userSubHash AND idempotency_key_hash = :idempotencyKeyHash " +
            "AND status = 'COMPLETED' AND expires_at <= clock_timestamp()")
    int deleteExpiredCompletedRecordIfExists(@Param("userSubHash") String userSubHash, @Param("idempotencyKeyHash") String idempotencyKeyHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ir FROM IdempotencyRecord ir WHERE ir.userSubHash = :userSubHash AND ir.idempotencyKeyHash = :idempotencyKeyHash")
    Optional<IdempotencyRecord> lockExistingIdempotencyRecord(@Param("userSubHash") String userSubHash, @Param("idempotencyKeyHash") String idempotencyKeyHash);

    @Modifying
    @Query(nativeQuery = true, value = "DELETE FROM inventory.idempotency_records WHERE status = 'COMPLETED' AND expires_at <= clock_timestamp()")
    void deleteAllExpiredCompletedRecords();
}