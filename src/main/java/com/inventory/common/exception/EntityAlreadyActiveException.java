package com.inventory.common.exception;

public class EntityAlreadyActiveException extends RuntimeException {
    public EntityAlreadyActiveException(String message) {
        super(message);
    }
}