package com.inventory.stockmovement.mapper;

import com.inventory.stockmovement.dto.response.StockMovementResponse;
import com.inventory.stockmovement.entity.StockMovement;
import org.springframework.stereotype.Component;

@Component
public class StockMovementMapperImpl implements StockMovementMapper {

    @Override
    public StockMovementResponse stockMovementToStockMovementResponse(StockMovement stockMovement, Long productId) {
        return new StockMovementResponse(
                stockMovement.getId(),
                productId,
                stockMovement.getInventoryVersion(),
                stockMovement.getStockMovementType(),
                stockMovement.getQuantityBefore(),
                stockMovement.getQuantityAfter(),
                stockMovement.getQuantityChanged(),
                stockMovement.getReason(),
                stockMovement.getCreatedAt(),
                stockMovement.getCorrectionOfId());
    }
}