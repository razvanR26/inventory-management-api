package com.inventory.category.dto.request;

import com.inventory.common.PatchField;
import io.swagger.v3.oas.annotations.media.Schema;


public class CategoryPatchRequest {

    @Schema(implementation = String.class,
            description = "When provided, updates the category name. The value must contain between 3 and 60 characters and cannot be null. If omitted, the existing name remains unchanged",
            minLength = 3,
            maxLength = 60)
    private PatchField<String> name = new PatchField<>();

    @Schema(implementation = String.class,
            description = "When provided, updates the category description. If omitted, the existing description remains unchanged. Set to null to clear the description. Blank values are not allowed",
            nullable = true,
            maxLength = 250)
    private PatchField<String> description = new PatchField<>();

    public CategoryPatchRequest() {
    }

    public void setName(PatchField<String> name) {
        this.name = name;
    }

    public void setDescription(PatchField<String> description) {
        this.description = description;
    }

    public PatchField<String> getName() {
        return name;
    }

    public PatchField<String> getDescription() {
        return description;
    }
}