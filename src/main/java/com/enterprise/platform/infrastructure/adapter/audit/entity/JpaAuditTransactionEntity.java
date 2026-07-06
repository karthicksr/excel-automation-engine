package com.enterprise.platform.infrastructure.adapter.audit.entity;

import com.enterprise.platform.core.domain.valueobject.AuditEvent;
import com.enterprise.platform.core.domain.valueobject.AuditStatus;
import jakarta.persistence.*;
import java.time.Instant;

/**
 * JPA Data Entity mapping explicitly onto the physical relational database table 'AUDIT_TRANSACTIONS'.
 */
@Entity
@Table(
    name = "AUDIT_TRANSACTIONS",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_correlation_id", columnNames = {"correlation_id"})
    },
    indexes = {
        @Index(name = "idx_audit_correlation", columnList = "correlation_id"),
        @Index(name = "idx_status_event", columnList = "audit_status, audit_event")
    }
)
public class JpaAuditTransactionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "correlation_id", nullable = false, length = 36)
    private String correlationId;

    @Column(name = "request_id", nullable = false, length = 36)
    private String requestId;

    @Column(name = "sender_email", nullable = false, length = 255)
    private String senderEmail;

    @Column(name = "subject_line", length = 512)
    private String subjectLine;

    @Column(name = "original_sharepoint_url", nullable = false, columnDefinition = "TEXT")
    private String originalSharePointUrl;

    @Column(name = "processed_sharepoint_url", columnDefinition = "TEXT")
    private String processedSharePointUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "audit_status", nullable = false, length = 50)
    private AuditStatus auditStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "audit_event", nullable = false, length = 50)
    private AuditEvent auditEvent;

    @Column(name = "error_code", length = 100)
    private String errorCode;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "llm_prompt", columnDefinition = "TEXT")
    private String llmPrompt;

    @Column(name = "llm_response", columnDefinition = "TEXT")
    private String llmResponse;

    @Column(name = "filter_json", columnDefinition = "TEXT")
    private String filterJson;

    @Column(name = "rows_read", nullable = false)
    private int rowsRead;

    @Column(name = "rows_filtered", nullable = false)
    private int rowsFiltered;

    @Column(name = "download_duration_ms", nullable = false)
    private long downloadDurationMs;

    @Column(name = "upload_duration_ms", nullable = false)
    private long uploadDurationMs;

    @Column(name = "total_execution_time_ms", nullable = false)
    private long totalExecutionTimeMs;

    @Column(name = "host_name", nullable = false, length = 255)
    private String hostName;

    @Column(name = "application_version", nullable = false, length = 50)
    private String applicationVersion;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    @Column(name = "created_time", nullable = false, updatable = false)
    private Instant createdTime;

    @Column(name = "updated_time", nullable = false)
    private Instant updatedTime;

    /** Zero-argument constructor required by JPA specifications. */
    public JpaAuditTransactionEntity() {}

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }
    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }
    public String getSenderEmail() { return senderEmail; }
    public void setSenderEmail(String senderEmail) { this.senderEmail = senderEmail; }
    public String getSubjectLine() { return subjectLine; }
    public void setSubjectLine(String subjectLine) { this.subjectLine = subjectLine; }
    public String getOriginalSharePointUrl() { return originalSharePointUrl; }
    public void setOriginalSharePointUrl(String originalSharePointUrl) { this.originalSharePointUrl = originalSharePointUrl; }
    public String getProcessedSharePointUrl() { return processedSharePointUrl; }
    public void setProcessedSharePointUrl(String processedSharePointUrl) { this.processedSharePointUrl = processedSharePointUrl; }
    public AuditStatus getAuditStatus() { return auditStatus; }
    public void setAuditStatus(AuditStatus auditStatus) { this.auditStatus = auditStatus; }
    public AuditEvent getAuditEvent() { return auditEvent; }
    public void setAuditEvent(AuditEvent auditEvent) { this.auditEvent = auditEvent; }
    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public String getLlmPrompt() { return llmPrompt; }
    public void setLlmPrompt(String llmPrompt) { this.llmPrompt = llmPrompt; }
    public String getLlmResponse() { return llmResponse; }
    public void setLlmResponse(String llmResponse) { this.llmResponse = llmResponse; }
    public String getFilterJson() { return filterJson; }
    public void setFilterJson(String filterJson) { this.filterJson = filterJson; }
    public int getRowsRead() { return rowsRead; }
    public void setRowsRead(int rowsRead) { this.rowsRead = rowsRead; }
    public int getRowsFiltered() { return rowsFiltered; }
    public void setRowsFiltered(int rowsFiltered) { this.rowsFiltered = rowsFiltered; }
    public long getDownloadDurationMs() { return downloadDurationMs; }
    public void setDownloadDurationMs(long downloadDurationMs) { this.downloadDurationMs = downloadDurationMs; }
    public long getUploadDurationMs() { return uploadDurationMs; }
    public void setUploadDurationMs(long uploadDurationMs) { this.uploadDurationMs = uploadDurationMs; }
    public long getTotalExecutionTimeMs() { return totalExecutionTimeMs; }
    public void setTotalExecutionTimeMs(long totalExecutionTimeMs) { this.totalExecutionTimeMs = totalExecutionTimeMs; }
    public String getHostName() { return hostName; }
    public void setHostName(String hostName) { this.hostName = hostName; }
    public String getApplicationVersion() { return applicationVersion; }
    public void setApplicationVersion(String applicationVersion) { this.applicationVersion = applicationVersion; }
    public int getRetryCount() { return retryCount; }
    public void setRetryCount(int retryCount) { this.retryCount = retryCount; }
    public Instant getCreatedTime() { return createdTime; }
    public void setCreatedTime(Instant createdTime) { this.createdTime = createdTime; }
    public Instant getUpdatedTime() { return updatedTime; }
    public void setUpdatedTime(Instant updatedTime) { this.updatedTime = updatedTime; }
}