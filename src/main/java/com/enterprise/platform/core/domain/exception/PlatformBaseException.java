package com.enterprise.platform.core.domain.exception;

/**
 * Root exception for all operational and domain anomalies within the platform.
 */
public abstract class PlatformBaseException extends RuntimeException {
    
    private final String errorCode;

    protected PlatformBaseException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    protected PlatformBaseException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}