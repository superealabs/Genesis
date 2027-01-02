package org.labs.genesis.dashboard.query;

import java.util.Locale;

public enum DashboardFilterOperator {

    EQ,
    NE,
    GT,
    GTE,
    LT,
    LTE,

    BETWEEN,
    IN,
    NOT_IN,

    CONTAINS,
    NOT_CONTAINS,
    STARTS_WITH,
    ENDS_WITH,

    IS_EMPTY,
    IS_NOT_EMPTY;

    public static DashboardFilterOperator parse(String raw) {

        if (raw == null || raw.isBlank()) {
            return EQ;
        }

        String normalized = raw.trim()
                .toLowerCase(Locale.ROOT)
                .replace('_', ' ')
                .replaceAll("\\s+", " ");

        return switch (normalized) {

            case "is", "=", "equals", "eq" -> EQ;

            case "is not", "!=", "<>",
                 "not equals", "ne" -> NE;

            case ">", "greater than",
                 "gt", "after" -> GT;

            case ">=", "greater than or equal",
                 "gte", "at least" -> GTE;

            case "<", "less than",
                 "lt", "before" -> LT;

            case "<=", "less than or equal",
                 "lte", "at most" -> LTE;

            case "between" -> BETWEEN;

            case "in", "is one of", "one of" -> IN;

            case "not in", "is not one of" -> NOT_IN;

            case "contains", "like" -> CONTAINS;

            case "doesn't contain",
                 "does not contain",
                 "not contains",
                 "not like" -> NOT_CONTAINS;

            case "starts with", "startswith" -> STARTS_WITH;

            case "ends with", "endswith" -> ENDS_WITH;

            case "is empty" -> IS_EMPTY;

            case "is not empty" -> IS_NOT_EMPTY;

            default -> throw new IllegalArgumentException(
                    "Unknown dashboard filter operator: " + raw
            );
        };
    }
}