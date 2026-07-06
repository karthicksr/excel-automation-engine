package com.enterprise.platform.infrastructure.adapter.excel.evaluation;

import com.enterprise.platform.core.domain.model.FilterInstruction;
import com.enterprise.platform.core.domain.valueobject.FilterOperator;
import com.enterprise.platform.core.domain.valueobject.LogicalOperator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;

/**
 * High-performance row evaluation processor resolving boolean filter logic matches (REQ-EX-001).
 * Supports complex text, relational, numeric, and boundary criteria comparisons.
 */
@Component
public class RowFilterEvaluator {

    private static final Logger log = LoggerFactory.getLogger(RowFilterEvaluator.class);

    /**
     * Evaluates a streaming data row against a collection of filter criteria rules.
     *
     * @param rowData         Map tracking column cell values indexed by column header names.
     * @param instructions    List containing domain filter conditions to execute.
     * @param logicalOperator Joining operator (AND / OR) grouping the filters.
     * @return boolean true if the row data matches the conditional matrix rules.
     */
    public boolean evaluateRow(Map<String, String> rowData, List<FilterInstruction> instructions, LogicalOperator logicalOperator) {
        if (instructions == null || instructions.isEmpty()) {
            return true; // Pass through if no filtering constraints are specified
        }

        if (logicalOperator == LogicalOperator.OR) {
            for (FilterInstruction instruction : instructions) {
                if (matchesCondition(rowData, instruction)) {
                    return true;
                }
            }
            return false;
        } else { // Handle default fallback tracking for LOGICAL AND chains
            for (FilterInstruction instruction : instructions) {
                if (!matchesCondition(rowData, instruction)) {
                    return false;
                }
            }
            return true;
        }
    }

    private boolean matchesCondition(Map<String, String> rowData, FilterInstruction instruction) {
        String columnName = instruction.columnName();
        // Resolve target column cell value; map missing properties to blank string spaces
        String cellValue = rowData.getOrDefault(columnName, "").trim();
        FilterOperator operator = instruction.operator();
        List<String> criteriaValues = instruction.operationalValues();

        try {
            return switch (operator) {
                case EQUALS -> criteriaValues.stream().anyMatch(val -> cellValue.equalsIgnoreCase(val.trim()));
                case NOT_EQUALS -> criteriaValues.stream().noneMatch(val -> cellValue.equalsIgnoreCase(val.trim()));
                case CONTAINS -> criteriaValues.stream().anyMatch(val -> cellValue.toLowerCase().contains(val.trim().toLowerCase()));
                case STARTS_WITH -> criteriaValues.stream().anyMatch(val -> cellValue.toLowerCase().startsWith(val.trim().toLowerCase()));
                case ENDS_WITH -> criteriaValues.stream().anyMatch(val -> cellValue.toLowerCase().endsWith(val.trim().toLowerCase()));
                case GREATER_THAN -> compareNumeric(cellValue, criteriaValues.getFirst()) > 0;
                case LESS_THAN -> compareNumeric(cellValue, criteriaValues.getFirst()) < 0;
                case GREATER_THAN_OR_EQUALS -> compareNumeric(cellValue, criteriaValues.getFirst()) >= 0;
                case LESS_THAN_OR_EQUALS -> compareNumeric(cellValue, criteriaValues.getFirst()) <= 0;
                case BETWEEN -> evaluateBetween(cellValue, criteriaValues);
            };
        } catch (Exception e) {
            log.debug("Row comparison evaluation skipped for column [{}]: Data type mismatch.", columnName);
            return false;
        }
    }

    private int compareNumeric(String cellValue, String criteriaValue) {
        double cellNum = Double.parseDouble(cellValue);
        double critNum = Double.parseDouble(criteriaValue);
        return Double.compare(cellNum, critNum);
    }

    private boolean evaluateBetween(String cellValue, List<String> criteriaValues) {
        if (criteriaValues.size() < 2) {
            return false;
        }
        double cellNum = Double.parseDouble(cellValue);
        double startNum = Double.parseDouble(criteriaValues.get(0));
        double endNum = Double.parseDouble(criteriaValues.get(1));
        return cellNum >= startNum && cellNum <= endNum;
    }
}