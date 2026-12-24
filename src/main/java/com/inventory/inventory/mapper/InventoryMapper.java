package com.inventory.inventory.mapper;

import com.inventory.inventory.dto.response.InventoryResponse;
import com.inventory.inventory.entity.Inventory;
import com.inventory.inventory.enums.StockStatus;
import com.inventory.inventory.repository.projection.InventoryListProjection;

public interface InventoryMapper {

    InventoryResponse inventoryToInventoryResponse(Inventory inventory, StockStatus stockStatus);

    InventoryResponse inventoryProjectionToInventoryResponse(InventoryListProjection inventoryListProjection, StockStatus stockStatus);
}