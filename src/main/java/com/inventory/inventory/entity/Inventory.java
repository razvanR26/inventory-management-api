package com.inventory.inventory.entity;

import com.inventory.common.exception.InvalidRequestException;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.time.Instant;

@Entity
@Table(name = "inventory")
public class Inventory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(name = "product_id", nullable = false)
    private Long productId;

    @NotNull
    private Long quantity = 0L;

    @Version
    private Long version;

    @Generated(event = EventType.INSERT)
    @Column(name = "updated_at", insertable = false, updatable = false)
    private Instant updatedAt;

    protected Inventory() {
    }

    public Inventory(Long productId) {
        this.productId = productId;
    }

    public void updateQuantity(Long quantityAfter) {
        if(quantityAfter == null) {
            throw new InvalidRequestException("Quantity cannot be null");
        }
        if(quantityAfter < 0 || quantityAfter > 1000000) {
            throw new InvalidRequestException("Quantity must be between 0 and 1.000.000");
        }
        quantity = quantityAfter;
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public Long getQuantity() {
        return quantity;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}