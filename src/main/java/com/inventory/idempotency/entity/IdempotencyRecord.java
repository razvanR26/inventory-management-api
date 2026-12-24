package com.inventory.idempotency.entity;

import com.inventory.idempotency.enums.IdempotencyStatus;
import com.inventory.common.exception.InvalidStateTransitionException;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.generator.EventType;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

import java.time.Instant;

@Entity
@Table(name = "idempotency_records")
public class IdempotencyRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(min = 64, max = 64)
    @Pattern(regexp = "^[0-9a-f]{64}$")
    @Column(name = "user_sub_hash")
    private String userSubHash;

    @NotBlank
    @Size(min = 64, max = 64)
    @Pattern(regexp = "^[0-9a-f]{64}$")
    @Column(name = "idempotency_key_hash")
    private String idempotencyKeyHash;

    @NotBlank
    @Size(min = 64, max = 64)
    @Pattern(regexp = "^[0-9a-f]{64}$")
    private String requestHash;

    @NotNull
    @Enumerated(EnumType.STRING)
    private IdempotencyStatus status;

    @JdbcTypeCode(value = SqlTypes.JSON)
    private JsonNode responseBody;

    @Min(100)
    @Max(599)
    private Integer responseStatus;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    @Generated(event = EventType.INSERT)
    @Column(name = "expires_at", insertable = false, updatable = false)
    private Instant expiresAt;

    private Instant completedAt;

    protected IdempotencyRecord() {
    }

    public IdempotencyRecord(String userSubHash, String idempotencyKeyHash, String requestHash) {
        this.userSubHash = userSubHash;
        this.idempotencyKeyHash = idempotencyKeyHash;
        this.requestHash = requestHash;
        status = IdempotencyStatus.IN_PROGRESS;
    }

    public void complete(int responseStatus, JsonNode responseBody) {
        if(status != IdempotencyStatus.IN_PROGRESS) {
            throw new InvalidStateTransitionException("Only IN_PROGRESS records can be completed");
        }
        if(responseStatus < 100 || responseStatus > 599) {
            throw new IllegalArgumentException("ResponseStatus must be between 100 and 599");
        }
        if(responseBody == null) {
            throw new IllegalArgumentException("Response body cannot be null");
        }
        this.responseStatus = responseStatus;
        this.responseBody = responseBody;
        completedAt = Instant.now();
        status = IdempotencyStatus.COMPLETED;
    }

    public String getRequestHash() {
        return requestHash;
    }

    public IdempotencyStatus getStatus() {
        return status;
    }

    public JsonNode getResponseBody() {
        return responseBody;
    }

    public Integer getResponseStatus() {
        return responseStatus;
    }
}