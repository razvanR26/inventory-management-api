package com.inventory.supplier.dto.request;

import com.inventory.common.PatchField;
import io.swagger.v3.oas.annotations.media.Schema;

public class SupplierPatchRequest {

    @Schema(implementation = String.class,
            description = "When provided, updates the supplier name. The value must contain between 3 and 100 characters, must be unique and cannot be null. If omitted, the existing name remains unchanged",
            minLength = 3,
            maxLength = 100)
    private PatchField<String> name = new PatchField<>();

    @Schema(implementation = String.class,
            description = "When provided, updates the supplier email. The value must be a valid email. If omitted, the existing email remains unchanged. Set to null to clear the email. Blank values are not allowed",
            format = "email",
            nullable = true,
            minLength = 1,
            maxLength = 254)
    private PatchField<String> email = new PatchField<>();

    @Schema(implementation = String.class,
            description = "When provided, updates the supplier address. If omitted, the existing address remains unchanged. Set to null to clear the address. Blank values are not allowed",
            nullable = true,
            minLength = 1,
            maxLength = 250)
    private PatchField<String> address = new PatchField<>();

    @Schema(implementation = String.class,
            description = "When provided, updates the supplier telephone. Accepts a 10-digit local number starting with 07 or an international number prefixed with + or 00. Two numbers can be provided separated by |. Each international number can contain at most 15 digits. If omitted, the existing telephone remains unchanged. Set to null to clear the telephone. Blank values are not allowed",
            minLength = 1,
            nullable = true,
            maxLength = 30)
    private PatchField<String> telephone = new PatchField<>();

    public SupplierPatchRequest() {
    }

    public PatchField<String> getName() {
        return name;
    }

    public void setName(PatchField<String> name) {
        this.name = name;
    }

    public PatchField<String> getEmail() {
        return email;
    }

    public void setEmail(PatchField<String> email) {
        this.email = email;
    }

    public PatchField<String> getAddress() {
        return address;
    }

    public void setAddress(PatchField<String> address) {
        this.address = address;
    }

    public PatchField<String> getTelephone() {
        return telephone;
    }

    public void setTelephone(PatchField<String> telephone) {
        this.telephone = telephone;
    }
}