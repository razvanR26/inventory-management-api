package com.inventory.report.controller;

import com.inventory.report.dto.ReportSummaryResponse;
import com.inventory.report.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Reports", description = "Operations for retrieving warehouse inventory summary reports")
@ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
@ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
@ApiResponse(responseCode = "429", ref = "#/components/responses/TooManyRequests")
@ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/summary")
    @ApiResponse(responseCode = "200", description = "OK")
    @Operation(summary = "Get inventory summary report",
            description = "Retrieves a summary of warehouse inventory, including active product, category, and supplier counts, stock status counts, and total available quantity. The total available quantity includes stock belonging to inactive products")
    public ResponseEntity<ReportSummaryResponse> showSummaryReport() {
        return ResponseEntity.ok(reportService.showSummaryReport());
    }
}