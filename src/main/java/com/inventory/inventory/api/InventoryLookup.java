package com.inventory.inventory.api;

import java.util.Collection;
import java.util.Map;

public interface InventoryLookup {

    Map<Long, Long> findProductIdsByInventoryIds(Collection<Long> inventoryIds);

    Long findProductIdByInventoryId(Long inventoryId);

    Long findInventoryIdByProductId(Long productId);
}