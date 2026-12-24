package com.inventory.report.service;

import com.inventory.category.api.CategoryLookup;
import com.inventory.inventory.api.InventorySummaryCreator;
import com.inventory.inventory.api.InventorySummarySnapshot;
import com.inventory.product.api.ProductLookup;
import com.inventory.report.dto.ReportSummaryResponse;
import com.inventory.supplier.api.SupplierLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {

    private final ProductLookup productLookup;
    private final CategoryLookup categoryLookup;
    private final SupplierLookup supplierLookup;
    private final InventorySummaryCreator inventorySummaryCreator;

    public ReportService(ProductLookup productLookup, CategoryLookup categoryLookup, SupplierLookup supplierLookup,
                         InventorySummaryCreator inventorySummaryCreator) {
        this.productLookup = productLookup;
        this.categoryLookup = categoryLookup;
        this.supplierLookup = supplierLookup;
        this.inventorySummaryCreator = inventorySummaryCreator;
    }

    @Transactional(readOnly = true)
    public ReportSummaryResponse showSummaryReport() {
        InventorySummarySnapshot inventorySummarySnapshot = inventorySummaryCreator.findInventorySummary();
        long activeProducts = productLookup.countActiveProducts();
        long outOfStockProducts = inventorySummarySnapshot.outOfStockProducts();
        long lowStockProducts = inventorySummarySnapshot.lowStockProducts();
        long inStockProducts = inventorySummarySnapshot.inStockProducts();
        long totalAvailableQuantity = inventorySummarySnapshot.totalAvailableQuantity();
        long activeCategories = categoryLookup.countActiveCategories();
        long activeSuppliers = supplierLookup.countActiveSuppliers();
        return new ReportSummaryResponse(
                activeProducts,
                outOfStockProducts,
                lowStockProducts,
                inStockProducts,
                totalAvailableQuantity,
                activeCategories,
                activeSuppliers);
    }
}