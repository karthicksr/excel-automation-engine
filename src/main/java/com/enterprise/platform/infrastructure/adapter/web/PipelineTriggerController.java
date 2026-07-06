package com.enterprise.platform.infrastructure.adapter.web;

import com.enterprise.platform.core.domain.model.CorrelationContext;
import com.enterprise.platform.core.domain.model.EmailMessageContext;
import com.enterprise.platform.core.ports.inbound.ProcessEmailUseCase;
import com.enterprise.platform.infrastructure.adapter.web.dto.PipelineExecutionRequest;
import com.enterprise.platform.infrastructure.adapter.web.dto.PipelineExecutionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.UUID;

/**
 * Primary Inbound Web Adapter exposing endpoints to execute spreadsheet slicing requests via standard REST APIs.
 */
@RestController
@RequestMapping("/api/v1/pipeline")
@Tag(name = "Data Automation Pipeline Trigger Engine", description = "Endpoints to manually trigger streaming dataset evaluations.")
public class PipelineTriggerController {

    private static final Logger log = LoggerFactory.getLogger(PipelineTriggerController.class);
    private final ProcessEmailUseCase pipelineService;

    /**
     * Constructs the controller adapter using explicit clean Constructor Injection patterns.
     */
    public PipelineTriggerController(ProcessEmailUseCase pipelineService) {
        this.pipelineService = pipelineService;
    }

    /**
     * Manually triggers the asynchronous end-to-end spreadsheet filtering automation pipeline.
     *
     * @param request Validated payload containing the target file URL and filtering metadata.
     * @return ResponseEntity containing tracking keys and a 202 Accepted operational execution code.
     */
    @PostMapping("/execute")
    @Operation(summary = "Execute Asynchronous Sheet Slicing", description = "Accepts user expressions, extracts matching file content streamingly, and returns a transaction tracking token.")
    @ApiResponse(responseCode = "202", description = "The request payload passed initial schema validations and has been successfully queued for processing.")
    public ResponseEntity<PipelineExecutionResponse> triggerPipeline(@Valid @RequestBody PipelineExecutionRequest request) {
        String correlationId = CorrelationContext.getCorrelationId();
        String requestId = CorrelationContext.getRequestId();
        
        log.info("[CID: {}] REST interface manual trigger intercepted from sender authority: [{}]", correlationId, request.senderEmail());

        // Synthesize an email domain context from the incoming REST call parameters to fulfill REQ-EV-004 constraints
        String structuredEmailBodySimulator = "%s\n%s".formatted(request.sharePointUrl(), request.instructions());
        String pseudoMessageId = "API-TRG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        EmailMessageContext standardDomainContext = new EmailMessageContext(
            pseudoMessageId,
            request.senderEmail(),
            "API MANUAL TRIGGER EXECUTION PIPELINE RUN",
            structuredEmailBodySimulator
        );

        // Hand the execution context over to our underlying domain port use case interface
        pipelineService.process(standardDomainContext);

        PipelineExecutionResponse standardResponsePayload = new PipelineExecutionResponse(
            correlationId,
            "PROCESSING",
            "Pipeline execution successfully triggered and queued into the execution infrastructure.",
            Instant.now()
        );

        return ResponseEntity.status(HttpStatus.ACCEPTED).body(standardResponsePayload);
    }
}