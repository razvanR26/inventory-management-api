package com.inventory.inventory.controller;

import com.inventory.inventory.dto.response.InventoryResponse;
import com.inventory.inventory.enums.StockStatus;
import com.inventory.inventory.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/inventory")
@Validated
@Tag(name = "Inventory", description = "Operations for retrieving and searching a product's inventory")
@ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
@ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
@ApiResponse(responseCode = "429", ref = "#/components/responses/TooManyRequests")
@ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/{productId}")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @Operation(summary = "Get inventory by product ID",
            description = "Retrieves the inventory associated with the specified product, including its current quantity, version, last update timestamp, and calculated stock status. The operation fails if no inventory exists for the specified product")
    public ResponseEntity<InventoryResponse> findInventoryByProductId(@PathVariable @Positive Long productId) {
        return ResponseEntity.ok(inventoryService.findInventoryByProductId(productId));
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @Operation(summary = "Search inventory",
            description = "Retrieves a paginated list of inventory items based on the provided filters and sorting criteria. By default, only active products are included. SKU filtering uses exact, case-insensitive matching, while name filtering supports partial, case-insensitive matching")
    public ResponseEntity<Page<InventoryResponse>> findInventoryUsingFilters(@RequestParam(defaultValue = "0") @Min(0) int page,
                                                                             @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
                                                                             @RequestParam(required = false) @Size(max = 30) String sku,
                                                                             @RequestParam(required = false) @Size(max = 100) String name,
                                                                             @RequestParam(required = false) @Positive Long categoryId,
                                                                             @RequestParam(required = false) @Positive Long supplierId,
                                                                             @RequestParam(defaultValue = "true") boolean active,
                                                                             @RequestParam(required = false) StockStatus stockStatus,
                                                                             @RequestParam(defaultValue = "productId,asc") String sortProperties) {
        return ResponseEntity.ok(inventoryService.findInventoryUsingFilters(page, size, sku, name, categoryId, supplierId, active, stockStatus, sortProperties));
    }
}