package com.inventory.supplier.controller;

import com.inventory.supplier.dto.request.SupplierCreationRequest;
import com.inventory.supplier.dto.request.SupplierPatchRequest;
import com.inventory.supplier.dto.response.SupplierResponse;
import com.inventory.supplier.service.SupplierService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/suppliers")
@Validated
@Tag(name = "Suppliers", description = "Operations for creating, retrieving, updating, and managing supplier activation status")
@ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
@ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
@ApiResponse(responseCode = "429", ref = "#/components/responses/TooManyRequests")
@ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @PostMapping
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @Operation(summary = "Create a supplier", description = "Creates a new supplier using the provided details. Returns the created supplier with HTTP 201 Created")
    public ResponseEntity<SupplierResponse> createSupplier(@RequestBody @Valid SupplierCreationRequest supplierCreationRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(supplierService.createSupplier(supplierCreationRequest));
    }

    @GetMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @Operation(summary = "Get supplier by ID", description = "Retrieves a supplier by its unique identifier")
    public ResponseEntity<SupplierResponse> findSupplierById(@PathVariable Long id) {
        return ResponseEntity.ok(supplierService.findSupplierById(id));
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @Operation(summary = "Search suppliers", description = "Retrieves a paginated list of suppliers based on the provided filters and sorting criteria. By default, only active suppliers are included. Both name and email filters support partial, case-insensitive matching")
    public ResponseEntity<Page<SupplierResponse>> showAllSuppliers(@RequestParam(defaultValue = "0") @Min(0) int page,
                                                                   @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
                                                                   @RequestParam(defaultValue = "true") boolean active,
                                                                   @RequestParam(required = false) @Size(max = 100) String name,
                                                                   @RequestParam(required = false) @Size(max = 254) String email,
                                                                   @RequestParam(defaultValue = "id,asc") String sortProperties) {
        return ResponseEntity.ok(supplierService.findSuppliersUsingFilters(page, size, active, name, email, sortProperties));
    }

    @PatchMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @Operation(summary = "Update supplier details", description = "Partially updates an existing supplier using the provided fields. Only the supplied fields are considered for modification")
    public ResponseEntity<SupplierResponse> updateSupplier(@PathVariable Long id, @RequestBody SupplierPatchRequest supplierPatchRequest) {
        return ResponseEntity.ok(supplierService.updateSupplier(id, supplierPatchRequest));
    }

    @PostMapping("/{id}/activate")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @Operation(summary = "Activate a supplier", description = "Activates an existing supplier. The operation fails if the supplier is already active")
    public ResponseEntity<SupplierResponse> activateSupplier(@PathVariable Long id) {
        return ResponseEntity.ok(supplierService.activateSupplier(id));
    }

    @PostMapping("/{id}/deactivate")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @Operation(summary = "Deactivate a supplier", description = "Deactivates an existing supplier. The operation fails if the supplier is already inactive or has active product-supplier associations")
    public ResponseEntity<SupplierResponse> deactivateSupplier(@PathVariable Long id) {
        return ResponseEntity.ok(supplierService.deactivateSupplier(id));
    }
}