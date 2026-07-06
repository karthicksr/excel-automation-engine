package com.enterprise.platform.core.domain.exception;

/**
 * Thrown when external infrastructure dependencies (e.g., SharePoint, Mail Server, LLM Gateway) fail.
 */
public class InfrastructureAdapterException extends PlatformBaseException {

    public InfrastructureAdapterException(String errorCode, String message) {
        super(errorCode, message);
    }

    public InfrastructureAdapterException(String errorCode, String message, Throwable cause) {
        super(errorCode, message, cause);
    }
}