package com.enterprise.platform.infrastructure.adapter.llm.json;

import com.enterprise.platform.core.domain.exception.BusinessValidationException;
import com.enterprise.platform.core.domain.valueobject.FilterOperator;
import com.enterprise.platform.core.domain.valueobject.LogicalOperator;
import com.enterprise.platform.infrastructure.adapter.llm.dto.LlmConditionDto;
import com.enterprise.platform.infrastructure.adapter.llm.dto.LlmFilterResponseDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Structural JSON content analysis engine ensuring compliance with validation rules.
 */
@Component
public class JsonSchemaValidator {

    private static final Logger log = LoggerFactory.getLogger(JsonSchemaValidator.class);
    private final ObjectMapper objectMapper;

    public JsonSchemaValidator(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Sanitizes and transforms raw text payloads into validated transfer models.
     *
     * @param rawJson Raw string payload returned from remote LLM endpoints.
     * @return Fully validated structural data response DTO.
     */
    public LlmFilterResponseDto validateAndDeSerialize(String rawJson) {
        if (rawJson == null || rawJson.isBlank()) {
            throw new BusinessValidationException("ERR_LLM_EMPTY_RESPONSE", "The response from the language model is empty.");
        }

        // Clean out any conversational markdown syntax wrappers added by the model
        String sanitizedJson = sanitizeJsonString(rawJson);

        try {
            LlmFilterResponseDto responseDto = objectMapper.readValue(sanitizedJson, LlmFilterResponseDto.class);
            validateStructure(responseDto);
            return responseDto;
        } catch (BusinessValidationException e) {
            throw e;
        } catch (Exception e) {
            log.error("JSON normalization or schema structural evaluation failure. Raw input: [{}]", sanitizedJson, e);
            throw new BusinessValidationException("ERR_LLM_MALFORMED_JSON", "The model output failed structural validation checks: " + e.getMessage());
        }
    }

    private String sanitizeJsonString(String input) {
        String data = input.trim();
        if (data.startsWith("```")) {
            // Strip out markdown header wrappers
            data = data.replaceAll("^```[a-zA-Z]*\\n", "");
            // Strip out trailing markdown wrappers
            data = data.replaceAll("\\n```$", "");
            data = data.replaceAll("```$", "");
        }
        return data.trim();
    }

    private void validateStructure(LlmFilterResponseDto target) {
        if (target.targetSheetName() == null || target.targetSheetName().isBlank()) {
            throw new BusinessValidationException("ERR_LLM_INVALID_SHEET", "The structural JSON is missing the target worksheet designator key.");
        }

        try {
            LogicalOperator.valueOf(target.logicalOperator().toUpperCase());
        } catch (Exception e) {
            throw new BusinessValidationException("ERR_LLM_INVALID_LOGIC_OP", "Unsupported logical operator found: [" + target.logicalOperator() + "]");
        }

        if (target.conditions() == null || target.conditions().isEmpty()) {
            throw new BusinessValidationException("ERR_LLM_MISSING_CONDITIONS", "The structural JSON contains no column validation filtering blocks.");
        }

        for (LlmConditionDto condition : target.conditions()) {
            if (condition.columnName() == null || condition.columnName().isBlank()) {
                throw new BusinessValidationException("ERR_LLM_INVALID_COLUMN", "A column configuration entry is missing an explicit target column name.");
            }
            try {
                FilterOperator.valueOf(condition.operator().toUpperCase());
            } catch (Exception e) {
                throw new BusinessValidationException("ERR_LLM_INVALID_FILTER_OP", "The column filter contains an unsupported comparison operator: [" + condition.operator() + "]");
            }
            if (condition.values() == null || condition.values().isEmpty()) {
                throw new BusinessValidationException("ERR_LLM_INVALID_VALUES", "The filter mapping for column [" + condition.columnName() + "] is missing criteria values.");
            }
        }
    }
}