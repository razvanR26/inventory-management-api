package com.inventory.product.controller;

import com.inventory.product.dto.request.ProductActivateRequest;
import com.inventory.product.dto.request.ProductCreateRequest;
import com.inventory.product.dto.request.ProductPatchRequest;
import com.inventory.product.dto.response.ProductResponse;
import com.inventory.product.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/products")
@Validated
@Tag(name = "Products", description = "Operations for creating, retrieving, updating, and managing product activation status")
@ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
@ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
@ApiResponse(responseCode = "429", ref = "#/components/responses/TooManyRequests")
@ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @Operation(summary = "Create a product",
            description = "Creates a new product using the provided details, establishes its initial product-supplier association, and initializes its inventory. Returns the created product with HTTP 201 Created")
    public ResponseEntity<ProductResponse> createProduct(@RequestBody @Valid ProductCreateRequest productCreateRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.createProduct(productCreateRequest));
    }

    @GetMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @Operation(summary = "Get product by ID",
            description = "Retrieves a product by its unique identifier")
    public ResponseEntity<ProductResponse> findProductById(@PathVariable Long id) {
        return ResponseEntity.ok(productService.findProductById(id));
    }

    @GetMapping("/sku/{sku}")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @Operation(summary = "Get product by SKU",
            description = "Retrieves a product using its unique Stock Keeping Unit (SKU)")
    public ResponseEntity<ProductResponse> findProductBySku(@PathVariable @NotBlank @Size(min = 3, max = 30) String sku) {
        return ResponseEntity.ok(productService.findProductBySku(sku));
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @Operation(summary = "Search products",
            description = "Retrieves a paginated list of products based on the provided filters and sorting criteria. By default, only active products are included. Both SKU and name filters support partial, case-insensitive matching")
    public ResponseEntity<Page<ProductResponse>> findProductsUsingFilters(@RequestParam(defaultValue = "0") @Min(0) int page,
                                                                          @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
                                                                          @RequestParam(defaultValue = "true") boolean active,
                                                                          @RequestParam(required = false) @Size(max = 30) String sku,
                                                                          @RequestParam(required = false) @Size(max = 100) String name,
                                                                          @RequestParam(required = false) @DecimalMin("0.00") BigDecimal minPrice,
                                                                          @RequestParam(required = false) @DecimalMin("0.00") BigDecimal maxPrice,
                                                                          @RequestParam(required = false) @Positive Long categoryId,
                                                                          @RequestParam(defaultValue = "id,asc") String sortProperties) {
        return ResponseEntity.ok(productService.findProductsUsingFilters(page, size, active, sku, name, minPrice, maxPrice, categoryId, sortProperties));
    }

    @PatchMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @Operation(summary = "Update product details",
            description = "Partially updates an existing product using the provided fields. Only the supplied fields are considered for modification")
    public ResponseEntity<ProductResponse> updateProduct(@PathVariable Long id, @RequestBody ProductPatchRequest productPatchRequest) {
        return  ResponseEntity.ok(productService.updateProduct(id, productPatchRequest));
    }

    @PostMapping("/{id}/activate")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @Operation(summary = "Activate a product",
            description = "Activates an existing product and creates a new product-supplier association. The operation fails if the product is already active")
    public ResponseEntity<ProductResponse> activateProduct(@PathVariable Long id, @RequestBody @Valid ProductActivateRequest productActivateRequest) {
        return ResponseEntity.ok(productService.activateProduct(id, productActivateRequest));
    }

    @PostMapping("/{id}/deactivate")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @Operation(summary = "Deactivate a product",
            description = "Deactivates an existing product and closes all its active product-supplier associations. The operation fails if the product is already inactive")
    public ResponseEntity<ProductResponse> deactivateProduct(@PathVariable Long id) {
        return ResponseEntity.ok(productService.deactivateProduct(id));
    }
}