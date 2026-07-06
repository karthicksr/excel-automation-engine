package com.enterprise.platform.infrastructure.adapter.web.dto;

import java.time.Instant;

/**
 * Standardized data transfer object representing the response layout for an asynchronous API execution trigger.
 */
public record PipelineExecutionResponse(
    String correlationId,
    String status,
    String message,
    Instant timestamp
) {}