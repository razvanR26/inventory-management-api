package com.inventory.inventory.mapper;

import com.inventory.inventory.dto.response.InventoryResponse;
import com.inventory.inventory.entity.Inventory;
import com.inventory.inventory.enums.StockStatus;
import com.inventory.inventory.repository.projection.InventoryListProjection;
import org.springframework.stereotype.Component;

@Component
public class InventoryMapperImpl implements InventoryMapper {

    @Override
    public InventoryResponse inventoryToInventoryResponse(Inventory inventory, StockStatus stockStatus) {
        return new InventoryResponse(
                inventory.getId(),
                inventory.getProductId(),
                inventory.getQuantity(),
                inventory.getVersion(),
                inventory.getUpdatedAt(),
                stockStatus);
    }

    @Override
    public InventoryResponse inventoryProjectionToInventoryResponse(InventoryListProjection inventoryListProjection, StockStatus stockStatus) {
        return new InventoryResponse(
                inventoryListProjection.getId(),
                inventoryListProjection.getProductId(),
                inventoryListProjection.getQuantity(),
                inventoryListProjection.getVersion(),
                inventoryListProjection.getUpdatedAt(),
                stockStatus);
    }
}