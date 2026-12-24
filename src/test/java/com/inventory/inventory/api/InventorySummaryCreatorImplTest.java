package com.inventory.inventory.api;

import com.inventory.inventory.repository.InventoryRepository;
import com.inventory.inventory.repository.projection.InventorySummaryProjection;
import com.inventory.product.api.ProductLookup;
import com.inventory.product.api.ProductSummarySnapshot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class InventorySummaryCreatorImplTest {

    @Mock
    private ProductLookup productLookup;

    @Mock
    private InventoryRepository inventoryRepository;

    @InjectMocks
    private InventorySummaryCreatorImpl inventorySummaryCreatorImpl;

    @Test
    public void findInventorySummaryCalculatesStockIndicatorsAndTotalQuantity() {
        InventorySummaryProjection projection1 = mock(InventorySummaryProjection.class);
        when(projection1.getProductId()).thenReturn(1L);
        when(projection1.getQuantity()).thenReturn(0L);
        InventorySummaryProjection projection2 = mock(InventorySummaryProjection.class);
        when(projection2.getProductId()).thenReturn(2L);
        when(projection2.getQuantity()).thenReturn(5L);
        InventorySummaryProjection projection3 = mock(InventorySummaryProjection.class);
        when(projection3.getProductId()).thenReturn(3L);
        when(projection3.getQuantity()).thenReturn(8L);
        InventorySummaryProjection projection4 = mock(InventorySummaryProjection.class);
        when(projection4.getProductId()).thenReturn(4L);
        when(projection4.getQuantity()).thenReturn(7L);
        when(inventoryRepository.findProductIdAndQuantityForSummary()).thenReturn(List.of(projection1, projection2, projection3, projection4));
        when(productLookup.findProductSummaries(List.of(1L, 2L, 3L, 4L))).thenReturn(List.of((new ProductSummarySnapshot(1L, 5L, true)),
                (new ProductSummarySnapshot(2L, 5L, true)), (new ProductSummarySnapshot(3L, 5L, true)), (new ProductSummarySnapshot(4L, 5L, false))));
        InventorySummarySnapshot inventorySummarySnapshot = inventorySummaryCreatorImpl.findInventorySummary();
        long outOfStockProducts = inventorySummarySnapshot.outOfStockProducts();
        long lowStockProducts = inventorySummarySnapshot.lowStockProducts();
        long inStockProducts = inventorySummarySnapshot.inStockProducts();
        long totalAvailableQuantity = inventorySummarySnapshot.totalAvailableQuantity();
        assertEquals(1, outOfStockProducts);
        assertEquals(1, lowStockProducts);
        assertEquals(1, inStockProducts);
        assertEquals(20, totalAvailableQuantity);
    }
}