package com.inventory.category.controller;

import com.inventory.category.dto.request.CategoryCreationRequest;
import com.inventory.category.dto.request.CategoryPatchRequest;
import com.inventory.category.dto.response.CategoryResponse;
import com.inventory.category.service.CategoryService;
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
@RequestMapping("/api/v1/categories")
@Validated
@Tag(name = "Categories", description = "Operations for creating, retrieving, updating, and managing category activation status")
@ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
@ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
@ApiResponse(responseCode = "429", ref = "#/components/responses/TooManyRequests")
@ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @PostMapping
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @Operation(summary = "Create a category", description = "Creates a new category using the provided details. Returns the created category with HTTP 201 Created")
    public ResponseEntity<CategoryResponse> createCategory(@RequestBody @Valid CategoryCreationRequest categoryCreationRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(categoryService.createCategory(categoryCreationRequest));
    }

    @GetMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @Operation(summary = "Get category by ID", description = "Retrieves a category by its unique identifier")
    public ResponseEntity<CategoryResponse> findCategoryById(@PathVariable Long id) {
        return ResponseEntity.ok(categoryService.findCategoryById(id));
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @Operation(summary = "Search categories", description = "Retrieves a paginated list of categories based on the provided filters and sorting criteria. By default, only active categories are included. Name filter supports partial, case-insensitive matching")
    public ResponseEntity<Page<CategoryResponse>> showAllCategories(@RequestParam(defaultValue = "0") @Min(0) int page,
                                                                    @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
                                                                    @RequestParam(defaultValue = "true") boolean active,
                                                                    @RequestParam(required = false) @Size(max = 60) String name,
                                                                    @RequestParam(defaultValue = "id,asc") String sortProperties) {
        return ResponseEntity.ok(categoryService.findCategoriesUsingFilters(page, size, active, name, sortProperties));
    }


    @PatchMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @Operation(summary = "Update category details", description = "Partially updates an existing category using the provided fields. Only the supplied fields are considered for modification")
    public ResponseEntity<CategoryResponse> updateCategory(@PathVariable Long id, @RequestBody CategoryPatchRequest categoryPatchRequest) {
        return  ResponseEntity.ok(categoryService.updateCategory(id, categoryPatchRequest));
    }

    @PostMapping("/{id}/activate")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @Operation(summary = "Activate a category", description = "Activates an existing category. The operation fails if the category is already active")
    public ResponseEntity<CategoryResponse> activateCategory(@PathVariable Long id) {
        return ResponseEntity.ok(categoryService.activateCategory(id));
    }

    @PostMapping("/{id}/deactivate")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @Operation(summary = "Deactivate a category", description = "Deactivates an existing category. The operation fails if the category is already inactive")
    public ResponseEntity<CategoryResponse> deactivateCategory(@PathVariable Long id) {
        return ResponseEntity.ok(categoryService.deactivateCategory(id));
    }
}