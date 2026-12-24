package com.inventory.productsupplier.entity;

public class InvalidCloseTimeException extends RuntimeException {
    public InvalidCloseTimeException(String message) {
        super(message);
    }
}