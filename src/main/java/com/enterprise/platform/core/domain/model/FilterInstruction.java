package com.enterprise.platform.core.domain.model;

import com.enterprise.platform.core.domain.valueobject.FilterOperator;
import java.util.List;

/**
 * Immutable domain entity containing localized filtering parameters for a target column.
 */
public record FilterInstruction(
    String columnName,
    FilterOperator operator,
    List<String> operationalValues
) {
    public FilterInstruction {
        if (columnName == null || columnName.isBlank()) {
            throw new IllegalArgumentException("Target column selection parameter cannot be null or blank.");
        }
        if (operator == null) {
            throw new IllegalArgumentException("Filter operator transformation target parameter cannot be null.");
        }
        if (operationalValues == null || operationalValues.isEmpty()) {
            throw new IllegalArgumentException("Filter parameter data validation block cannot be null or empty.");
        }
    }
}