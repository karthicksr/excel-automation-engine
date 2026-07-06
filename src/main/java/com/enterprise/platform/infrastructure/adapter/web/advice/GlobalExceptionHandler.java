package com.enterprise.platform.infrastructure.adapter.web.advice;

import com.enterprise.platform.core.domain.exception.BusinessValidationException;
import com.enterprise.platform.core.domain.exception.InfrastructureAdapterException;
import com.enterprise.platform.core.domain.model.CorrelationContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Centralized global exception handler intercepting failures and formatting uniform error responses[cite: 3].
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Technical Record template representing structural JSON error output bodies.
     */
    public record ErrorDetailPayload(
        String correlationId,
        String errorCode,
        String errorMessage,
        Instant timestamp,
        Map<String, String> fieldViolations
    ) {}

    @ExceptionHandler(BusinessValidationException.class)
    public ResponseEntity<ErrorDetailPayload> handleValidationBreach(BusinessValidationException ex) {
        log.warn("[CID: {}] Intercepting business rule validation exception: Code [{}], Details [{}]", 
                CorrelationContext.getCorrelationId(), ex.getErrorCode(), ex.getMessage());
                
        ErrorDetailPayload payload = new ErrorDetailPayload(
            CorrelationContext.getCorrelationId(),
            ex.getErrorCode(),
            ex.getMessage(),
            Instant.now(),
            null
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(payload);
    }

    @ExceptionHandler(InfrastructureAdapterException.class)
    public ResponseEntity<ErrorDetailPayload> handleAdapterException(InfrastructureAdapterException ex) {
        log.error("[CID: {}] Intercepting external integration adapter infrastructure failure: Code [{}], Details [{}]", 
                CorrelationContext.getCorrelationId(), ex.getErrorCode(), ex.getMessage());
                
        ErrorDetailPayload payload = new ErrorDetailPayload(
            CorrelationContext.getCorrelationId(),
            ex.getErrorCode(),
            "An infrastructure component failure occurred while processing this operation. Please retry later.",
            Instant.now(),
            null
        );
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(payload);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDetailPayload> handleSchemaViolations(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error -> 
            errors.put(error.getField(), error.getDefaultMessage())
        );
        
        log.warn("[CID: {}] REST payload constraint validation failed with [{}] explicit syntax parameter breaches.", 
                CorrelationContext.getCorrelationId(), errors.size());

        ErrorDetailPayload payload = new ErrorDetailPayload(
            CorrelationContext.getCorrelationId(),
            "ERR_REST_SCHEMA_VIOLATION",
            "The incoming request failed structural constraint validation checks.",
            Instant.now(),
            errors
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(payload);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDetailPayload> handleGenericSystemFault(Exception ex) {
        log.error("[CID: {}] Critical unhandled system exception encountered inside core operations thread.", 
                CorrelationContext.getCorrelationId(), ex);
                
        ErrorDetailPayload payload = new ErrorDetailPayload(
            CorrelationContext.getCorrelationId(),
            "ERR_SYS_UNEXPECTED_FAILURE",
            "A generic internal system error occurred. Please contact infrastructure engineering.",
            Instant.now(),
            null
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(payload);
    }
}