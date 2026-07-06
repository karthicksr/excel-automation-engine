package com.enterprise.platform.core.domain.valueobject;

/**
 * Defines granular workflow transaction events within the execution lifecycle.
 */
public enum AuditEvent {
    RECEIVED,
    VALIDATION_STARTED,
    VALIDATION_FAILED,
    VALIDATED,
    SHAREPOINT_VALIDATION_STARTED,
    SHAREPOINT_VALIDATION_SUCCESS,
    SHAREPOINT_DOWNLOAD_STARTED,
    SHAREPOINT_DOWNLOAD_SUCCESS,
    SHAREPOINT_UPLOAD_STARTED,
    SHAREPOINT_UPLOAD_SUCCESS,
    LLM_STARTED,
    LLM_SUCCESS,
    LLM_FAILED,
    EXCEL_STARTED,
    EXCEL_SUCCESS,
    EMAIL_SENT,
    SUCCESS,
    FAILED
}