package com.inventory.productsupplier.controller;

import com.inventory.productsupplier.dto.request.ProductSupplierCreateRequest;
import com.inventory.productsupplier.dto.response.ProductSupplierResponse;
import com.inventory.productsupplier.service.ProductSupplierService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/product-suppliers")
@Validated
@Tag(name = "Product-Suppliers", description = "Operations for creating, retrieving, searching, and closing product-supplier associations")
@ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
@ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
@ApiResponse(responseCode = "429", ref = "#/components/responses/TooManyRequests")
@ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
public class ProductSupplierController {

    private final ProductSupplierService productSupplierService;

    public ProductSupplierController(ProductSupplierService productSupplierService) {
        this.productSupplierService = productSupplierService;
    }

    @PostMapping("/{productId}")
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @Operation(summary = "Create a product-supplier association",
            description = "Creates a new product-supplier association for the specified product. Both the product and supplier must be active, and an active association between them must not already exist. Returns the created association with HTTP 201 Created")
    public ResponseEntity<ProductSupplierResponse> createProductSupplierAssociation(@PathVariable @Positive Long productId, @Valid @RequestBody ProductSupplierCreateRequest productSupplierCreateRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productSupplierService.createProductSupplierAssociation(productId, productSupplierCreateRequest.supplierId(),
                productSupplierCreateRequest.purchasePrice()));
    }

    @GetMapping("/{productId}")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @Operation(summary = "Search product-supplier associations",
            description = "Retrieves a paginated list of product-supplier associations for the specified product based on the provided filters and sorting criteria. If the active filter is omitted, both active and inactive associations are included")
    public ResponseEntity<Page<ProductSupplierResponse>> findProductSuppliersUsingFilters(@PathVariable @Positive Long productId,
                                                                                          @RequestParam(defaultValue = "0") @Min(0) int page,
                                                                                          @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
                                                                                          @RequestParam(required = false) Boolean active,
                                                                                          @RequestParam(required = false) @Positive Long supplierId,
                                                                                          @RequestParam(defaultValue = "id,asc") String sortProperties) {
        return ResponseEntity.ok(productSupplierService.findProductSuppliersUsingFilters(productId, page, size, active, supplierId, sortProperties));
    }

    @GetMapping("/{productId}/{productSupplierId}")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @Operation(summary = "Get a product-supplier association by ID",
            description = "Retrieves a product-supplier association by its ID for the specified product")
    public ResponseEntity<ProductSupplierResponse> findIndividualAssociationForProduct(@PathVariable @Positive Long productId, @PathVariable @Positive Long productSupplierId) {
        return ResponseEntity.ok(productSupplierService.findIndividualAssociationForProduct(productId, productSupplierId));
    }

    @PostMapping("/{productId}/{productSupplierId}/close")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @Operation(summary = "Close a product-supplier association",
            description = "Closes an existing product-supplier association for the specified product. The operation fails if the association is already closed or if closing it would leave the product without any active associations")
    public ResponseEntity<ProductSupplierResponse> closeIndividualAssociationForProduct(@PathVariable @Positive Long productId, @PathVariable @Positive Long productSupplierId) {
        return ResponseEntity.ok(productSupplierService.closeProductSupplierAssociation(productSupplierId, productId));
    }
}