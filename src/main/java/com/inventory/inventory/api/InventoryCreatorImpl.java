package com.inventory.inventory.api;

import com.inventory.inventory.service.InventoryService;
import org.springframework.stereotype.Component;

@Component
public class InventoryCreatorImpl implements InventoryCreator {

    private final InventoryService inventoryService;

    public InventoryCreatorImpl(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @Override
    public void createInventory(Long productId) {
        inventoryService.createInventory(productId);
    }
}