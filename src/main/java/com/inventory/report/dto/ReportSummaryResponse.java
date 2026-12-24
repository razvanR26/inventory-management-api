package com.inventory.report.dto;

public record ReportSummaryResponse(
        long activeProducts,
        long outOfStockProducts,
        long lowStockProducts,
        long inStockProducts,
        long totalAvailableQuantity,
        long activeCategories,
        long activeSuppliers
) {}