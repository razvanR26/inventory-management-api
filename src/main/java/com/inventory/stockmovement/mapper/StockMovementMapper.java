package com.inventory.stockmovement.mapper;

import com.inventory.stockmovement.dto.response.StockMovementResponse;
import com.inventory.stockmovement.entity.StockMovement;

public interface StockMovementMapper {

    StockMovementResponse stockMovementToStockMovementResponse(StockMovement stockMovement, Long productId);
}