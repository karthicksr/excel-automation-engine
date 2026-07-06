package com.enterprise.platform.core.domain.model;

import java.util.UUID;

/**
 * Manages thread-scoped tracking identifiers to guarantee absolute end-to-end trace mapping visibility.
 */
public final class CorrelationContext {

    private static final ThreadLocal<String> CORRELATION_ID_HOLDER = new ThreadLocal<>();
    private static final ThreadLocal<String> REQUEST_ID_HOLDER = new ThreadLocal<>();

    private CorrelationContext() {
        // Prevent instantiation of utility context wrapper
    }

    /**
     * Instantiates or sets tracking contexts for the active thread execution loop.
     * 
     * @param correlationId Extracted or generated transaction identifier.
     * @param requestId     Unique tracking identifier for the active invocation step.
     */
    public static void setContext(String correlationId, String requestId) {
        CORRELATION_ID_HOLDER.set(correlationId != null ? correlationId : UUID.randomUUID().toString());
        REQUEST_ID_HOLDER.set(requestId != null ? requestId : UUID.randomUUID().toString());
    }

    /**
     * Retrieves the current correlation ID bound to the execution thread.
     * 
     * @return String correlation identifier block.
     */
    public static String getCorrelationId() {
        if (CORRELATION_ID_HOLDER.get() == null) {
            CORRELATION_ID_HOLDER.set(UUID.randomUUID().toString());
        }
        return CORRELATION_ID_HOLDER.get();
    }

    /**
     * Retrieves the active request ID bound to the execution thread.
     * 
     * @return String request tracking identifier.
     */
    public static String getRequestId() {
        if (REQUEST_ID_HOLDER.get() == null) {
            REQUEST_ID_HOLDER.set(UUID.randomUUID().toString());
        }
        return REQUEST_ID_HOLDER.get();
    }

    /**
     * Clears out ThreadLocal references to eliminate context leakage across pooled threads.
     */
    public static void clearContext() {
        CORRELATION_ID_HOLDER.remove();
        REQUEST_ID_HOLDER.remove();
    }
}