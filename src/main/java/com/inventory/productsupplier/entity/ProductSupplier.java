package com.inventory.productsupplier.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "product_supplier")
public class ProductSupplier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(name = "product_id", nullable = false, updatable = false)
    private Long productId;

    @NotNull
    @Column(name = "supplier_id", nullable = false, updatable = false)
    private Long supplierId;

    @NotNull
    @Column(name = "purchase_price")
    @DecimalMin(value = "0", inclusive = false)
    @Digits(integer = 10, fraction = 2)
    private BigDecimal purchasePrice;

    private boolean active = true;

    @Generated(event = EventType.INSERT)
    @Column(name = "valid_from", insertable = false, updatable = false)
    private Instant validFrom;

    private Instant validUntil;

    protected ProductSupplier() {
    }

    public ProductSupplier(Long productId, Long supplierId, BigDecimal purchasePrice) {
        this.productId = productId;
        this.supplierId = supplierId;
        this.purchasePrice = purchasePrice;
    }

    public void close(Instant closeAt) {
        if(closeAt == null) {
            throw new InvalidCloseTimeException("CloseAt cannot be null");
        }
        if(!active) {
            throw new ProductSupplierAlreadyClosedException("This ProductSupplier association is already closed");
        }
        if(validFrom == null) {
            throw new IllegalStateException("Cannot close a ProductSupplier association before it is persisted");
        }
        if(closeAt.isBefore(validFrom)) {
            throw new InvalidCloseTimeException("CloseAt must be equal or after validFrom");
        }
        active = false;
        validUntil = closeAt;
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public Long getSupplierId() {
        return supplierId;
    }

    public BigDecimal getPurchasePrice() {
        return purchasePrice;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getValidFrom() {
        return validFrom;
    }

    public Instant getValidUntil() {
        return validUntil;
    }
}