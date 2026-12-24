package com.inventory.productsupplier.entity;

public class ProductSupplierAlreadyClosedException extends RuntimeException {
    public ProductSupplierAlreadyClosedException(String message) {
        super(message);
    }
}