package com.enterprise.platform.core.domain.valueobject;

/**
 * Represents the supported operators for column filtering expressions.
 */
public enum FilterOperator {
    EQUALS,
    NOT_EQUALS,
    LESS_THAN,
    GREATER_THAN,
    LESS_THAN_OR_EQUALS,
    GREATER_THAN_OR_EQUALS,
    CONTAINS,
    STARTS_WITH,
    ENDS_WITH,
    BETWEEN
}