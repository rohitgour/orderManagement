package com.fynxt.ordermanagement.exception;

/**
 * Thrown when a requested entity (Order, Position) cannot be found.
 * Maps to HTTP 404.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}