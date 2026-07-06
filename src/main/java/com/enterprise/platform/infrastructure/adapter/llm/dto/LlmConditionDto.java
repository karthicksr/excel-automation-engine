package com.enterprise.platform.infrastructure.adapter.llm.dto;

import java.util.List;

/**
 * Infrastructure DTO representing an individual column structural filter criteria boundary.
 */
public record LlmConditionDto(
    String columnName,
    String operator,
    List<String> values
) {}