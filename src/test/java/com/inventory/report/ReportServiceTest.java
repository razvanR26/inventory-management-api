package com.inventory.report;

import com.inventory.category.api.CategoryLookup;
import com.inventory.inventory.api.InventorySummaryCreator;
import com.inventory.inventory.api.InventorySummarySnapshot;
import com.inventory.product.api.ProductLookup;
import com.inventory.report.dto.ReportSummaryResponse;
import com.inventory.report.service.ReportService;
import com.inventory.supplier.api.SupplierLookup;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ReportServiceTest {

    @Mock
    private ProductLookup productLookup;

    @Mock
    private CategoryLookup categoryLookup;

    @Mock
    private SupplierLookup supplierLookup;

    @Mock
    private InventorySummaryCreator inventorySummaryCreator;

    @InjectMocks
    private ReportService reportService;

    @Test
    public void showSummaryReportCombinesAllSummaryValues() {
        when(inventorySummaryCreator.findInventorySummary()).thenReturn(new InventorySummarySnapshot(2, 4, 7, 29));
        when(productLookup.countActiveProducts()).thenReturn(13L);
        when(categoryLookup.countActiveCategories()).thenReturn(5L);
        when(supplierLookup.countActiveSuppliers()).thenReturn(6L);
        ReportSummaryResponse reportSummaryResponse = reportService.showSummaryReport();
        assertEquals(13, reportSummaryResponse.activeProducts());
        assertEquals(2, reportSummaryResponse.outOfStockProducts());
        assertEquals(4, reportSummaryResponse.lowStockProducts());
        assertEquals(7, reportSummaryResponse.inStockProducts());
        assertEquals(29, reportSummaryResponse.totalAvailableQuantity());
        assertEquals(5, reportSummaryResponse.activeCategories());
        assertEquals(6, reportSummaryResponse.activeSuppliers());
    }
}