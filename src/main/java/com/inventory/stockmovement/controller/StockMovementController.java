package com.inventory.stockmovement.controller;

import com.inventory.stockmovement.dto.request.CorrectionRequest;
import com.inventory.stockmovement.dto.request.SearchByUserRequest;
import com.inventory.stockmovement.dto.request.StockMovementRequest;
import com.inventory.stockmovement.dto.response.StockMovementResponse;
import com.inventory.stockmovement.enums.StockMovementType;
import com.inventory.stockmovement.service.StockMovementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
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

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/stock-movements")
@Validated
@Tag(name = "Stock-Movements", description = "Operations for recording, retrieving, searching, and correcting stock movements")
@ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
@ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
@ApiResponse(responseCode = "429", ref = "#/components/responses/TooManyRequests")
@ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
public class StockMovementController {

    private final StockMovementService stockMovementService;

    public StockMovementController(StockMovementService stockMovementService) {
        this.stockMovementService = stockMovementService;
    }

    @PostMapping
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @ApiResponse(responseCode = "422", ref = "#/components/responses/UnprocessableContent")
    @Operation(summary = "Create a stock movement",
            description = "Records a stock movement for the specified product and updates its inventory quantity. Supports STOCK_IN, STOCK_OUT, and ADJUSTMENT movement types. STOCK_IN movements are only allowed for active products. Requires an Idempotency-Key header and returns the created stock movement with HTTP 201 Created")
    public ResponseEntity<StockMovementResponse> createStockMovement(@RequestBody @Valid StockMovementRequest stockMovementRequest,
                                                                     @Parameter(description = "Idempotency key used to prevent duplicate request processing. Must not be blank",
                                                                             schema = @Schema(minLength = 1, maxLength = 255)) @RequestHeader("Idempotency-Key") String idempotencyKey) {
        return ResponseEntity.status(HttpStatus.CREATED).body(stockMovementService.createStockMovement(stockMovementRequest, idempotencyKey));
    }

    @GetMapping("/{stockMovementId}")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @Operation(summary = "Get stock movement by ID",
            description = "Retrieves a stock movement by its unique identifier")
    public ResponseEntity<StockMovementResponse> findStockMovementById(@PathVariable @Positive Long stockMovementId) {
        return ResponseEntity.ok(stockMovementService.findStockMovementById(stockMovementId));
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @Operation(summary = "Search stock movements",
            description = "Retrieves a paginated list of stock movements based on the provided filters and sorting criteria. The fromDate boundary is inclusive, while the toDate boundary is exclusive")
    public ResponseEntity<Page<StockMovementResponse>> findStockMovementUsingFilters(@RequestParam(defaultValue = "0") @Min(0) int page,
                                                                                    @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
                                                                                    @RequestParam(required = false) @Positive Long productId,
                                                                                    @RequestParam(required = false) StockMovementType movementType,
                                                                                    @RequestParam(required = false) Instant fromDate,
                                                                                    @RequestParam(required = false) Instant toDate,
                                                                                    @RequestParam(defaultValue = "createdAt,desc") String sortProperties) {
        return ResponseEntity.ok(stockMovementService.findStockMovementUsingFilters(page, size, productId, movementType, null, fromDate, toDate, sortProperties));
    }

    @PostMapping("/search-by-user")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @Operation(summary = "Search stock movements by user",
            description = "Retrieves a paginated list of stock movements created by the specified user, based on the provided pagination and sorting parameters. The user subject is provided in the request body rather than URL query parameters to reduce its exposure in URL-based logs. The supplied subject is hashed before being compared with the stored creator identifier")
    public ResponseEntity<Page<StockMovementResponse>> searchByUser(@RequestBody @Valid SearchByUserRequest searchByUserRequest,
                                                                    @RequestParam(defaultValue = "0") @Min(0) int page,
                                                                    @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
                                                                    @RequestParam(defaultValue = "createdAt,desc") String sortProperties) {
        return ResponseEntity.ok(stockMovementService.findStockMovementUsingFilters(page, size, null, null, searchByUserRequest.createdBySub(),
                null, null, sortProperties));
    }

    @PostMapping("/{stockMovementId}/corrections")
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @ApiResponse(responseCode = "422", ref = "#/components/responses/UnprocessableContent")
    @Operation(summary = "Correct a stock movement",
            description = "Corrects an existing stock movement by recording a new ADJUSTMENT movement linked to the original movement. The original movement remains unchanged, and each movement can be corrected only once. Requires an Idempotency-Key header and returns the created correction with HTTP 201 Created")
    public ResponseEntity<StockMovementResponse> correctStockMovement(@PathVariable @Positive Long stockMovementId, @RequestBody @Valid CorrectionRequest correctionRequest,
                                                                      @Parameter(description = "Idempotency key used to prevent duplicate request processing. Must not be blank",
                                                                              schema = @Schema(minLength = 1, maxLength = 255)) @RequestHeader("Idempotency-Key") String idempotencyKey) {
        return ResponseEntity.status(HttpStatus.CREATED).body(stockMovementService.correctStockMovement(stockMovementId, correctionRequest, idempotencyKey));
    }
}