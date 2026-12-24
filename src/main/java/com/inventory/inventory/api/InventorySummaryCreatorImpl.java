package com.inventory.inventory.api;

import com.inventory.inventory.repository.InventoryRepository;
import com.inventory.inventory.repository.projection.InventorySummaryProjection;
import com.inventory.product.api.ProductLookup;
import com.inventory.product.api.ProductSummarySnapshot;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class InventorySummaryCreatorImpl implements InventorySummaryCreator {

    private final ProductLookup productLookup;
    private final InventoryRepository inventoryRepository;

    public InventorySummaryCreatorImpl(ProductLookup productLookup, InventoryRepository inventoryRepository) {
        this.productLookup = productLookup;
        this.inventoryRepository = inventoryRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public InventorySummarySnapshot findInventorySummary() {
        List<InventorySummaryProjection> inventorySummaryProjections = inventoryRepository.findProductIdAndQuantityForSummary();
        List<Long> productIds = inventorySummaryProjections.stream().map(InventorySummaryProjection::getProductId).toList();
        List<ProductSummarySnapshot> productSummarySnapshots = productLookup.findProductSummaries(productIds);
        Map<Long,ProductSummarySnapshot> productSummaryMap =
                productSummarySnapshots.stream()
                        .collect(Collectors.toMap(
                ProductSummarySnapshot::productId,
                snapshot -> snapshot
        ));
        long totalAvailableQuantity = 0;
        long outOfStockProducts = 0;
        long lowStockProducts = 0;
        long inStockProducts = 0;
        for(InventorySummaryProjection inventoryProjection: inventorySummaryProjections) {
            totalAvailableQuantity = totalAvailableQuantity + inventoryProjection.getQuantity();
            ProductSummarySnapshot productSnapshot = productSummaryMap.get(inventoryProjection.getProductId());
            if(productSnapshot.active()) {
                if(inventoryProjection.getQuantity() == 0) {
                    outOfStockProducts++;
                }
                else if(inventoryProjection.getQuantity() <= productSnapshot.minStock()) {
                    lowStockProducts++;
                } else inStockProducts++;
            }
        }
        return new InventorySummarySnapshot(outOfStockProducts, lowStockProducts, inStockProducts, totalAvailableQuantity);
    }
}