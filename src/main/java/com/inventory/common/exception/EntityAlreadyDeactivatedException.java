package com.inventory.common.exception;

public class EntityAlreadyDeactivatedException extends RuntimeException {
    public EntityAlreadyDeactivatedException(String message) {
        super(message);
    }
}