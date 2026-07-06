package com.enterprise.platform.core.domain.exception;

/**
 * Thrown when an inbound message or generated structural asset breaches data format rules.
 */
public class BusinessValidationException extends PlatformBaseException {

    public BusinessValidationException(String errorCode, String message) {
        super(errorCode, message);
    }

    public BusinessValidationException(String errorCode, String message, Throwable cause) {
        super(errorCode, message, cause);
    }
}