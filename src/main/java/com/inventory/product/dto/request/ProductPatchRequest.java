package com.inventory.product.dto.request;

import com.inventory.common.PatchField;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

public class ProductPatchRequest {

    @Schema(implementation = String.class,
            description = "When provided, updates the product name. The value must contain between 3 and 100 characters and cannot be null. If omitted, the existing name remains unchanged",
            minLength = 3,
            maxLength = 100)
    private PatchField<String> name = new PatchField<>();

    @Schema(implementation = String.class,
            description = "When provided, updates the product description. If omitted, the existing description remains unchanged. Set to null to clear the description. Blank values are not allowed",
            nullable = true,
            maxLength = 500)
    private PatchField<String> description = new PatchField<>();

    @Schema(implementation = BigDecimal.class,
            description = "When provided, updates the product price. The value must be positive, have at most 10 integer digits and 2 fractional digits, and cannot be null. If omitted, the existing price remains unchanged",
            minimum = "0.01",
            maximum = "9999999999.99",
            multipleOf = 0.01)
    private PatchField<BigDecimal> price = new PatchField<>();

    @Schema(implementation = Long.class,
            description = "When provided, updates the product minStock. The value must be non-negative and cannot be null. If omitted, the existing minStock remains unchanged",
            minimum = "0")
    private PatchField<Long> minStock = new PatchField<>();

    @Schema(implementation = Long.class,
            description = "When provided, updates the product category ID. The value must be positive, cannot be null, and must identify an active category. If omitted, the existing category remains unchanged",
            minimum = "1")
    private PatchField<Long> categoryId = new PatchField<>();

    public ProductPatchRequest() {
    }

    public PatchField<String> getName() {
        return name;
    }

    public void setName(PatchField<String> name) {
        this.name = name;
    }

    public PatchField<String> getDescription() {
        return description;
    }

    public void setDescription(PatchField<String> description) {
        this.description = description;
    }

    public PatchField<BigDecimal> getPrice() {
        return price;
    }

    public void setPrice(PatchField<BigDecimal> price) {
        this.price = price;
    }

    public PatchField<Long> getMinStock() {
        return minStock;
    }

    public void setMinStock(PatchField<Long> minStock) {
        this.minStock = minStock;
    }

    public PatchField<Long> getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(PatchField<Long> categoryId) {
        this.categoryId = categoryId;
    }
}