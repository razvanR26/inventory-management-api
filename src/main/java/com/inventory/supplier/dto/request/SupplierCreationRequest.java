package com.inventory.supplier.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SupplierCreationRequest(
        @NotBlank
        @Size(min = 3, max = 100)
        String name,
        @Email(regexp = "^[a-zA-Z\\d]([a-zA-Z\\d_-]*[a-zA-Z\\d])?(\\.[a-zA-Z\\d]([a-zA-Z\\d_-]*[a-zA-Z\\d])?)*" +
                "@[a-zA-Z\\d]([a-zA-Z\\d-]*[a-zA-Z\\d])?(\\.[a-zA-Z\\d]([a-zA-Z\\d-]*[a-zA-Z\\d])?)*\\.[a-zA-Z]{2,}$")
        @Size(max = 254)
        String email,
        @Size(max = 250)
        String address,
        @Size(max = 30)
        String telephone
        ) {
    public SupplierCreationRequest {
        if(name != null) {
            name = name.strip();
        }
        if(email != null) {
            email = email.strip();
            if(email.isBlank()) {
                email = null;
            }
        }
        if(address != null) {
            address = address.strip();
            if(address.isBlank()) {
                address = null;
            }
        }
        if(telephone != null) {
            telephone = telephone.strip();
            if(telephone.isBlank()) {
                telephone = null;
            }
        }
    }
}