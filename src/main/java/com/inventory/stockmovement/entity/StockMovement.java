package com.inventory.stockmovement.entity;

import com.inventory.stockmovement.enums.StockMovementType;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.time.Instant;

@Entity
@Table(name = "stock_movements")
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(name = "inventory_id", nullable = false)
    private Long inventoryId;

    @NotNull
    private Long inventoryVersion;

    @NotNull
    @Column(name = "type")
    @Enumerated(EnumType.STRING)
    private StockMovementType stockMovementType;

    @NotNull
    private Long quantityBefore;

    @NotNull
    private Long quantityAfter;

    @NotNull
    private Long quantityChanged;

    @NotBlank
    @Size(min = 5, max = 500)
    private String reason;

    @NotBlank
    @Size(min = 64, max = 64)
    @Pattern(regexp = "^[0-9a-f]{64}$")
    private String createdBy;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "correction_of_id")
    private Long correctionOfId;

    public StockMovement() {
    }

    public StockMovement(Long inventoryId, Long inventoryVersion, StockMovementType stockMovementType, Long quantityBefore, Long quantityAfter, Long quantityChanged,
                         String reason, String createdBy, Long correctionOfId) {
        this.inventoryId = inventoryId;
        this.inventoryVersion = inventoryVersion;
        this.stockMovementType = stockMovementType;
        this.quantityBefore = quantityBefore;
        this.quantityAfter = quantityAfter;
        this.quantityChanged = quantityChanged;
        this.reason = reason;
        this.createdBy = createdBy;
        this.correctionOfId = correctionOfId;
    }

    public Long getId() {
        return id;
    }

    public Long getInventoryId() {
        return inventoryId;
    }

    public Long getInventoryVersion() {
        return inventoryVersion;
    }

    public StockMovementType getStockMovementType() {
        return stockMovementType;
    }

    public Long getQuantityBefore() {
        return quantityBefore;
    }

    public Long getQuantityAfter() {
        return quantityAfter;
    }

    public Long getQuantityChanged() {
        return quantityChanged;
    }

    public String getReason() {
        return reason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Long getCorrectionOfId() {
        return correctionOfId;
    }
}