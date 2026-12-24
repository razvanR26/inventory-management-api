package com.inventory.product.service;

import com.inventory.common.exception.InvalidRequestException;

public class InvalidPriceRangeException extends InvalidRequestException {
    public InvalidPriceRangeException(String message) {
        super(message);
    }
}