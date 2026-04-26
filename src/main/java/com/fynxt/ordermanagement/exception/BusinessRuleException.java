package com.fynxt.ordermanagement.exception;

/**
 * Thrown when a domain business rule is violated (e.g. too many pending
 * orders, insufficient shares for a SELL).  Maps to HTTP 422.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}