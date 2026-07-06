package com.enterprise.platform.core.domain.valueobject;

/**
 * Defines the top-level processing lifecycle states for an inbound transaction.
 */
public enum AuditStatus {
    /** Request has been pulled from the mailbox and isolated. */
    RECEIVED,
    
    /** Core pipeline steps are running on the asset. */
    PROCESSING,
    
    /** Complete execution finished successfully without data processing or technical anomalies. */
    COMPLETED,
    
    /** The incoming content failed validation checks (e.g., malformed URL, missing criteria). */
    VALIDATION_ERROR,
    
    /** Downstream cloud infrastructure or platform systems threw operational failures. */
    INFRASTRUCTURE_ERROR,
    
    /** Unhandled generic system or JVM runtime exceptions occurred. */
    UNEXPECTED_FAILURE
}