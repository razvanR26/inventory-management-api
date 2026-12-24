package com.inventory.inventory.api;

import com.inventory.common.exception.ResourceNotFoundException;
import com.inventory.inventory.entity.Inventory;
import com.inventory.inventory.repository.InventoryRepository;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
public class InventoryStockOperationsImpl implements InventoryStockOperations {

    private final InventoryRepository inventoryRepository;

    public InventoryStockOperationsImpl(InventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public StockSnapshot getStockSnapshot(Long productId) {
        Inventory existingInventory = inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("An inventory record for this product does not exist"));
        return new StockSnapshot(existingInventory.getId(), existingInventory.getQuantity(), existingInventory.getVersion());
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public StockSnapshot updateQuantity(Long productId, Long quantityAfter, Long expectedVersion) {
        Inventory existingInventory = inventoryRepository.findByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("An inventory record for this product does not exist"));
        if(!expectedVersion.equals(existingInventory.getVersion())) {
            throw new OptimisticLockingFailureException("The sent version is not the same with the one in the entity");
        }
        existingInventory.updateQuantity(quantityAfter);
        inventoryRepository.flush();
        return new StockSnapshot(existingInventory.getId(), existingInventory.getQuantity(), existingInventory.getVersion());
    }
}