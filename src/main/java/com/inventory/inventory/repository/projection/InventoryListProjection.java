package com.inventory.inventory.repository.projection;

import java.time.Instant;

public interface InventoryListProjection {
    Long getId();
    Long getProductId();
    Long getQuantity();
    Long getVersion();
    Instant getUpdatedAt();
    Long getMinStock();
}