package com.enterprise.platform.core.domain.model;

import com.enterprise.platform.core.domain.valueobject.AuditEvent;
import com.enterprise.platform.core.domain.valueobject.AuditStatus;
import java.time.Instant;

/**
 * Pure domain model capturing the asynchronous execution transaction state metrics.
 */
public class AuditTransaction {
    private final String correlationId;
    private final String requestId;
    private final String senderEmail;
    private final String subjectLine;
    private String originalSharePointUrl;
    private String processedSharePointUrl;
    private AuditStatus auditStatus;
    private AuditEvent auditEvent;
    private String errorCode;
    private String errorMessage;
    private String llmPrompt;
    private String llmResponse;
    private String filterJson;
    private int rowsRead;
    private int rowsFiltered;
    private long downloadDurationMs;
    private long uploadDurationMs;
    private long totalExecutionTimeMs;
    private final String hostName;
    private final String applicationVersion;
    private int retryCount;
    private final Instant createdTime;
    private Instant updatedTime;

    public AuditTransaction(String correlationId, String requestId, String senderEmail, 
                            String subjectLine, String hostName, String applicationVersion) {
        this.correlationId = correlationId;
        this.requestId = requestId;
        this.senderEmail = senderEmail;
        this.subjectLine = subjectLine;
        this.hostName = hostName;
        this.applicationVersion = applicationVersion;
        this.auditStatus = AuditStatus.RECEIVED;
        this.auditEvent = AuditEvent.RECEIVED;
        this.createdTime = Instant.now();
        this.updatedTime = Instant.now();
    }

    // Workflow State Mutators
    public void updateStatus(AuditStatus status, AuditEvent event) {
        this.auditStatus = status;
        this.auditEvent = event;
        this.updatedTime = Instant.now();
    }

    public void registerFailure(String errorCode, String errorMessage, AuditStatus status, AuditEvent event) {
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.auditStatus = status;
        this.auditEvent = event;
        this.updatedTime = Instant.now();
    }

    // Getters and Setters for Domain Transitions
    public String getCorrelationId() { return correlationId; }
    public String getRequestId() { return requestId; }
    public String getSenderEmail() { return senderEmail; }
    public String getSubjectLine() { return subjectLine; }
    public String getOriginalSharePointUrl() { return originalSharePointUrl; }
    public void setOriginalSharePointUrl(String url) { this.originalSharePointUrl = url; }
    public String getProcessedSharePointUrl() { return processedSharePointUrl; }
    public void setProcessedSharePointUrl(String url) { this.processedSharePointUrl = url; }
    public AuditStatus getAuditStatus() { return auditStatus; }
    public AuditEvent getAuditEvent() { return auditEvent; }
    public String getErrorCode() { return errorCode; }
    public String getErrorMessage() { return errorMessage; }
    public String getLlmPrompt() { return llmPrompt; }
    public void setLlmPrompt(String prompt) { this.llmPrompt = prompt; }
    public String getLlmResponse() { return llmResponse; }
    public void setLlmResponse(String response) { this.llmResponse = response; }
    public String getFilterJson() { return filterJson; }
    public void setFilterJson(String json) { this.filterJson = json; }
    public int getRowsRead() { return rowsRead; }
    public void setRowsRead(int rows) { this.rowsRead = rows; }
    public int getRowsFiltered() { return rowsFiltered; }
    public void setRowsFiltered(int rows) { this.rowsFiltered = rows; }
    public long getDownloadDurationMs() { return downloadDurationMs; }
    public void setDownloadDurationMs(long duration) { this.downloadDurationMs = duration; }
    public long getUploadDurationMs() { return uploadDurationMs; }
    public void setUploadDurationMs(long duration) { this.uploadDurationMs = duration; }
    public long getTotalExecutionTimeMs() { return totalExecutionTimeMs; }
    public void setTotalExecutionTimeMs(long duration) { this.totalExecutionTimeMs = duration; }
    public String getHostName() { return hostName; }
    public String getApplicationVersion() { return applicationVersion; }
    public int getRetryCount() { return retryCount; }
    public void incrementRetryCount() { this.retryCount++; }
    public Instant getCreatedTime() { return createdTime; }
    public Instant getUpdatedTime() { return updatedTime; }
}