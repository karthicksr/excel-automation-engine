package com.enterprise.platform.core.service;

import com.enterprise.platform.core.domain.exception.BusinessValidationException;
import com.enterprise.platform.core.domain.exception.InfrastructureAdapterException;
import com.enterprise.platform.core.domain.model.AuditTransaction;
import com.enterprise.platform.core.domain.model.CorrelationContext;
import com.enterprise.platform.core.domain.model.EmailMessageContext;
import com.enterprise.platform.core.domain.model.FilterInstruction;
import com.enterprise.platform.core.domain.valueobject.AuditEvent;
import com.enterprise.platform.core.domain.valueobject.AuditStatus;
import com.enterprise.platform.core.domain.valueobject.LogicalOperator;
import com.enterprise.platform.core.ports.inbound.ProcessEmailUseCase;
import com.enterprise.platform.core.ports.outbound.AuditRepositoryPort;
import com.enterprise.platform.core.ports.outbound.DocumentStorageService;
import com.enterprise.platform.core.ports.outbound.LanguageModelClient;
import com.enterprise.platform.core.ports.outbound.NotificationSenderPort;
import com.enterprise.platform.infrastructure.adapter.email.parser.FirstLineEmailParser;
import com.enterprise.platform.infrastructure.adapter.email.parser.FirstLineEmailParser.ParsedEmailPayload;
import com.enterprise.platform.infrastructure.adapter.excel.StreamingPoiExcelProcessor;
import com.enterprise.platform.infrastructure.adapter.excel.StreamingPoiExcelProcessor.ProcessingMetrics;
import com.enterprise.platform.infrastructure.adapter.storage.compression.ZipStreamExtractor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import java.io.*;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Centralized Modular Monolith Workflow Coordinator executing end-to-end data pipelines (ADR-001)[cite: 1, 3].
 * Synchronizes domain layers, maps execution metrics, and applies granular exception recovery rules.
 */
@Service
public class EmailProcessingOrchestrator implements ProcessEmailUseCase {

    private static final Logger log = LoggerFactory.getLogger(EmailProcessingOrchestrator.class);
    private static final String APP_VERSION = "2026.1.0";

    private final AuditRepositoryPort auditRepository;
    private final DocumentStorageService storageService;
    private final LanguageModelClient llmClient;
    private final NotificationSenderPort notificationSender;
    private final FirstLineEmailParser emailParser;
    private final ZipStreamExtractor zipExtractor;
    private final StreamingPoiExcelProcessor excelProcessor;

    /**
     * Constructs the central workflow core using clean Constructor Injection patterns.
     */
    public EmailProcessingOrchestrator(AuditRepositoryPort auditRepository, DocumentStorageService storageService,
                                       LanguageModelClient llmClient, NotificationSenderPort notificationSender,
                                       FirstLineEmailParser emailParser, ZipStreamExtractor zipExtractor,
                                       StreamingPoiExcelProcessor excelProcessor) {
        this.auditRepository = auditRepository;
        this.storageService = storageService;
        this.llmClient = llmClient;
        this.notificationSender = notificationSender;
        this.emailParser = emailParser;
        this.zipExtractor = zipExtractor;
        this.excelProcessor = excelProcessor;
    }

    @Override
    @Retryable(
        retryFor = { InfrastructureAdapterException.class },
        maxAttempts = 3,
        backoff = @Backoff(delay = 2000, multiplier = 2.0) // 2s, 4s, 8s structural backoff intervals
    )
    public void process(EmailMessageContext emailContext) {
        String correlationId = CorrelationContext.getCorrelationId();
        String requestId = CorrelationContext.getRequestId();
        
        log.info("[CID: {}] Initializing core data automation orchestration engine instance loops.", correlationId);
        
        String hostName = resolveHostName();
        AuditTransaction audit = new AuditTransaction(
            correlationId, requestId, emailContext.senderEmail(), 
            emailContext.subjectLine(), hostName, APP_VERSION
        );

        // Pre-stage default blank markers for mandatory database tracking column fields
        audit.setOriginalSharePointUrl("PENDING_PARSING");
        audit = auditRepository.save(audit);

        Path workingDirectorySandbox = null;
        long startTimeMarker = System.currentTimeMillis();

        try {
            // Step 1: Parse inbound message structures according to REQ-EV-004[cite: 3]
            audit.updateStatus(AuditStatus.PROCESSING, AuditEvent.VALIDATION_STARTED);
            auditRepository.save(audit);

            ParsedEmailPayload parsedPayload = emailParser.parse(emailContext.rawEmailBody());
            audit.setOriginalSharePointUrl(parsedPayload.sharePointUrl());
            audit.updateStatus(AuditStatus.PROCESSING, AuditEvent.VALIDATED);
            auditRepository.save(audit);

            // Step 2: Establish isolated temporary sandbox filesystems (NFR-SEC-002)[cite: 3]
            workingDirectorySandbox = Files.createTempDirectory("automation_sandbox_" + correlationId);
            log.debug("[CID: {}] Ephemeral processing filesystem container staged: [{}]", correlationId, workingDirectorySandbox.toAbsolutePath());

            // Step 3: Stream target file assets down from remote storage locations (REQ-SP-002)[cite: 3]
            audit.updateStatus(AuditStatus.PROCESSING, AuditEvent.SHAREPOINT_DOWNLOAD_STARTED);
            auditRepository.save(audit);

            long downloadStart = System.currentTimeMillis();
            boolean isZipArchive = parsedPayload.sharePointUrl().toLowerCase().endsWith(".zip");
            
            Path finalTargetSpreadsheetFile;
            try (InputStream remoteBinaryStream = storageService.downloadFile(parsedPayload.sharePointUrl(), correlationId)) {
                // Intercept and extract archive configurations streamingly if required (REQ-SP-003)[cite: 3]
                finalTargetSpreadsheetFile = zipExtractor.processAndExtractIfRequired(
                    remoteBinaryStream, isZipArchive, workingDirectorySandbox
                );
            }
            
            long downloadEnd = System.currentTimeMillis();
            audit.setDownloadDurationMs(downloadEnd - downloadStart);
            audit.updateStatus(AuditStatus.PROCESSING, AuditEvent.SHAREPOINT_DOWNLOAD_SUCCESS);
            auditRepository.save(audit);

            // Step 4: Map user expressions to filter definitions via the LLM (REQ-LL-001)[cite: 3]
            audit.updateStatus(AuditStatus.PROCESSING, AuditEvent.LLM_STARTED);
            audit.setLlmPrompt(parsedPayload.instructions());
            auditRepository.save(audit);

            List<FilterInstruction> structuredInstructions = llmClient.parseFilterCriteria(parsedPayload.instructions(), correlationId);
            
            audit.setLlmResponse("SUCCESS_PARSED_RULES_COUNT: " + structuredInstructions.size());
            audit.setFilterJson(structuredInstructions.toString());
            audit.updateStatus(AuditStatus.PROCESSING, AuditEvent.LLM_SUCCESS);
            auditRepository.save(audit);

            // Step 5: Execute high-performance streaming spreadsheet transformations (REQ-EX-002)[cite: 3]
            audit.updateStatus(AuditStatus.PROCESSING, AuditEvent.EXCEL_STARTED);
            auditRepository.save(audit);

            Path sliceResultFile = workingDirectorySandbox.resolve("filtered_output_slice.xlsx");
            
            // Default target parameters according to modular core structural defaults[cite: 3]
            String targetSheet = "Sheet1";
            LogicalOperator defaultLogicalGate = LogicalOperator.AND;

            ProcessingMetrics metrics = excelProcessor.processFile(
                finalTargetSpreadsheetFile, sliceResultFile, targetSheet, structuredInstructions, defaultLogicalGate
            );

            audit.setRowsRead(metrics.totalRowsRead());
            audit.setRowsFiltered(metrics.totalRowsFiltered());
            audit.updateStatus(AuditStatus.PROCESSING, AuditEvent.EXCEL_SUCCESS);
            auditRepository.save(audit);

            // Step 6: Stream the newly sliced dataset back to remote repositories (REQ-EX-003)[cite: 3]
            audit.updateStatus(AuditStatus.PROCESSING, AuditEvent.SHAREPOINT_UPLOAD_STARTED);
            auditRepository.save(audit);

            long uploadStart = System.currentTimeMillis();
            String outputFileName = "Filtered_Slice_" + Instant.now().getEpochSecond() + "_" + finalTargetSpreadsheetFile.getFileName().toString();
            String generatedOutputUrl;
            
            try (InputStream resultStream = new BufferedInputStream(new FileInputStream(sliceResultFile.toFile()))) {
                Map<String, String> uploadMetadata = new HashMap<>();
                uploadMetadata.put("correlationId", correlationId);
                
                generatedOutputUrl = storageService.uploadFile(
                    "OutputWorkspace", outputFileName, resultStream, uploadMetadata
                );
            }
            
            long uploadEnd = System.currentTimeMillis();
            audit.setUploadDurationMs(uploadEnd - uploadStart);
            audit.setProcessedSharePointUrl(generatedOutputUrl);
            audit.updateStatus(AuditStatus.PROCESSING, AuditEvent.SHAREPOINT_UPLOAD_SUCCESS);
            auditRepository.save(audit);

            // Step 7: Dispatch success notification and finalize metrics[cite: 3]
            notificationSender.sendSuccessNotification(emailContext.senderEmail(), generatedOutputUrl, correlationId);
            
            long totalExecutionTime = System.currentTimeMillis() - startTimeMarker;
            audit.setTotalExecutionTimeMs(totalExecutionTime);
            audit.updateStatus(AuditStatus.COMPLETED, AuditEvent.SUCCESS);
            auditRepository.save(audit);
            
            log.info("[CID: {}] Automated transformation pipeline completed successfully within {} ms.", correlationId, totalExecutionTime);

        } catch (BusinessValidationException bve) {
            log.warn("[CID: {}] Structural business rule breach detected during pipeline run: [{}]", correlationId, bve.getMessage());
            handlePipelineFault(audit, bve.getErrorCode(), bve.getMessage(), AuditStatus.VALIDATION_ERROR, AuditEvent.VALIDATION_FAILED, emailContext.senderEmail(), startTimeMarker);
        } catch (InfrastructureAdapterException iae) {
            log.error("[CID: {}] Downstream infrastructure adapter generated an operational failure.", correlationId, iae);
            handlePipelineFault(audit, iae.getErrorCode(), iae.getMessage(), AuditStatus.INFRASTRUCTURE_ERROR, AuditEvent.LLM_FAILED, emailContext.senderEmail(), startTimeMarker);
            throw iae; // Propagate exception to trigger declarative backoff retry loops[cite: 3]
        } catch (Exception ex) {
            log.error("[CID: {}] Critical system anomaly intercepted within workflow loop.", correlationId, ex);
            handlePipelineFault(audit, "ERR_SYS_UNEXPECTED_FAILURE", ex.getMessage(), AuditStatus.UNEXPECTED_FAILURE, AuditEvent.FAILED, emailContext.senderEmail(), startTimeMarker);
        } finally {
            // Enforce explicit clean up of workspace sandboxes (NFR-SEC-002)[cite: 3]
            cleanUpTransientSandbox(workingDirectorySandbox, correlationId);
        }
    }

    private void handlePipelineFault(AuditTransaction audit, String code, String message, AuditStatus status, 
                                     AuditEvent event, String recipient, long startTime) {
        audit.registerFailure(code, message, status, event);
        audit.setTotalExecutionTimeMs(System.currentTimeMillis() - startTime);
        auditRepository.save(audit);
        notificationSender.sendFailureNotification(recipient, "[" + code + "] " + message, audit.getCorrelationId());
    }

    private void cleanUpTransientSandbox(Path path, String correlationId) {
        if (path == null || !Files.exists(path)) return;
        try (var stream = Files.walk(path)) {
            stream.sorted(java.util.Comparator.reverseOrder())
                  .map(Path::toFile)
                  .forEach(File::delete);
            log.debug("[CID: {}] Transient disk sandbox directory structures swept cleanly from space.", correlationId);
        } catch (IOException e) {
            log.error("[CID: {}] Maintenance error: Failed to purge sandbox file artifacts from local disk.", correlationId, e);
        }
    }

    private String resolveHostName() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "UNKNOWN_CLUSTER_NODE";
        }
    }
}