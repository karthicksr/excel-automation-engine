package com.enterprise.platform.infrastructure.adapter.llm.dto;

import java.util.List;

/**
 * Infrastructure DTO mapping directly onto the required strict structural JSON target layout.
 */
public record LlmFilterResponseDto(
    String targetSheetName,
    String logicalOperator,
    List<LlmConditionDto> conditions
) {}