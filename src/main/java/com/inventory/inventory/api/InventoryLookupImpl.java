package com.inventory.inventory.api;

import com.inventory.common.exception.ResourceNotFoundException;
import com.inventory.inventory.repository.InventoryRepository;
import com.inventory.inventory.repository.projection.InventoryProductIdProjection;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class InventoryLookupImpl implements InventoryLookup {

    private final InventoryRepository inventoryRepository;

    public InventoryLookupImpl(InventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long,Long> findProductIdsByInventoryIds(Collection<Long> inventoryIds) {
        if(inventoryIds.isEmpty()) {
            return Map.of();
        }
        List<InventoryProductIdProjection> inventoryProductIdProjection = inventoryRepository.findProductIdsByInventoryIds(inventoryIds);
        if(inventoryProductIdProjection.isEmpty()) {
            return Map.of();
        }
        Map<Long,Long> inventoryIdToProductId = new HashMap<>();
        for(InventoryProductIdProjection projection :inventoryProductIdProjection) {
            inventoryIdToProductId.put(projection.getInventoryId(), projection.getProductId());
        }
        return inventoryIdToProductId;
    }

    @Override
    @Transactional(readOnly = true)
    public Long findProductIdByInventoryId(Long inventoryId) {
        return inventoryRepository.findProductIdByInventoryId(inventoryId)
                .orElseThrow(() -> new ResourceNotFoundException("An inventory with that id does not exist"));
    }

    @Override
    @Transactional(readOnly = true)
    public Long findInventoryIdByProductId(Long productId) {
        return inventoryRepository.findInventoryIdByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("An inventory for that productId does not exist"));
    }
}