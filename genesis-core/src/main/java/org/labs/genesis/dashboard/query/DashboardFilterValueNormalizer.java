package org.labs.genesis.dashboard.query;

import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.dashboard.model.DashboardEnums.StatisticType;

import java.math.BigDecimal;
import java.sql.Types;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.*;

public final class DashboardFilterValueNormalizer {

    private DashboardFilterValueNormalizer() {
    }

    public static DashboardFilterValueType resolveType(ColumnMetadata column, StatisticType statistic) {

        if (statistic == StatisticType.COUNT || statistic == StatisticType.COUNT_DISTINCT) {

            return DashboardFilterValueType.LONG;
        }

        DashboardFilterValueType physicalType = resolveColumnType(column);

        if (statistic == StatisticType.SUM || statistic == StatisticType.AVG) {

            return switch (physicalType) {

                case INTEGER, LONG, DECIMAL ->
                        DashboardFilterValueType.DECIMAL;

                case FLOAT, DOUBLE ->
                        DashboardFilterValueType.DOUBLE;

                default -> throw new IllegalArgumentException("Invalid numeric aggregate filter type");
            };
        }

        // MIN, MAX et les sélections ordinaire conservent le type physique de la colonne.
        return physicalType;
    }

    private static DashboardFilterValueType resolveColumnType(ColumnMetadata column) {

        if (column == null) {
            throw new IllegalArgumentException("Missing dashboard filter column metadata");
        }

        String typeName = Objects.toString(column.getJdbcTypeName(), "").toLowerCase(Locale.ROOT);

        if ("uuid".equals(typeName)) {
            return DashboardFilterValueType.UUID;
        }

        if ("timestamptz".equals(typeName)
                || typeName.equals("timestamp with time zone")
                || column.isDateTimeTz()) {

            return DashboardFilterValueType.OFFSET_DATETIME;
        }

        if ("timetz".equals(typeName)
                || typeName.equals("time with time zone")
                || column.isTimeTz()) {

            return DashboardFilterValueType.OFFSET_TIME;
        }

        if (column.getJdbcDataType() == null) {
            return resolveLegacyType(column);
        }

        return switch (column.getJdbcDataType()) {

            case Types.TINYINT,
                 Types.SMALLINT,
                 Types.INTEGER ->
                    DashboardFilterValueType.INTEGER;

            case Types.BIGINT ->
                    DashboardFilterValueType.LONG;

            case Types.NUMERIC,
                 Types.DECIMAL ->
                    DashboardFilterValueType.DECIMAL;

            case Types.REAL ->
                    DashboardFilterValueType.FLOAT;

            case Types.FLOAT,
                 Types.DOUBLE ->
                    DashboardFilterValueType.DOUBLE;

            case Types.BOOLEAN,
                 Types.BIT ->
                    DashboardFilterValueType.BOOLEAN;

            case Types.CHAR,
                 Types.VARCHAR,
                 Types.LONGVARCHAR,
                 Types.NCHAR,
                 Types.NVARCHAR,
                 Types.LONGNVARCHAR ->
                    DashboardFilterValueType.TEXT;

            case Types.DATE ->
                    DashboardFilterValueType.DATE;

            case Types.TIME ->
                    DashboardFilterValueType.TIME;

            case Types.TIMESTAMP ->
                    DashboardFilterValueType.DATETIME;

            case Types.TIME_WITH_TIMEZONE ->
                    DashboardFilterValueType.OFFSET_TIME;

            case Types.TIMESTAMP_WITH_TIMEZONE ->
                    DashboardFilterValueType.OFFSET_DATETIME;

            default -> throw new IllegalArgumentException(
                    "Unsupported dashboard filter JDBC type: "
                            + typeName
            );
        };
    }

    private static DashboardFilterValueType resolveLegacyType(ColumnMetadata column) {

        String type = Objects.toString(column.getColumnType(), "").toLowerCase(Locale.ROOT);

        String javaType = Objects.toString(column.getType(), "").toLowerCase(Locale.ROOT);

        if (Set.of("boolean", "bool", "bit").contains(type)
                || "boolean".equals(javaType)
                || "java.lang.boolean".equals(javaType)) {
            return DashboardFilterValueType.BOOLEAN;
        }

        if ("uuid".equals(type) || "java.util.uuid".equals(javaType)) {
            return DashboardFilterValueType.UUID;
        }

        if (column.isDateTimeTz()) {
            return DashboardFilterValueType.OFFSET_DATETIME;
        }

        if (column.isTimeTz()) {
            return DashboardFilterValueType.OFFSET_TIME;
        }

        if (column.isDateTime()) {
            return DashboardFilterValueType.DATETIME;
        }

        if (column.isDate()) {
            return DashboardFilterValueType.DATE;
        }

        if (column.isTime()) {
            return DashboardFilterValueType.TIME;
        }

        if (column.isText()) {
            return DashboardFilterValueType.TEXT;
        }

        if (column.isNumericWithPrecision()) {
            return DashboardFilterValueType.DECIMAL;
        }

        if (column.isNumeric()) {

            return switch (javaType) {

                case "int", "integer", "java.lang.integer",
                     "short", "byte" -> DashboardFilterValueType.INTEGER;

                case "long", "java.lang.long" -> DashboardFilterValueType.LONG;

                case "float", "java.lang.float" -> DashboardFilterValueType.FLOAT;

                case "double", "java.lang.double" -> DashboardFilterValueType.DOUBLE;

                case "bigdecimal", "java.math.bigdecimal" -> DashboardFilterValueType.DECIMAL;

                default -> throw new IllegalArgumentException("Unknown legacy numeric type: " + javaType);
            };
        }

        throw new IllegalArgumentException("Unknown dashboard filter type for column: " + column.getName());
    }

    public static Object convert(
            DashboardFilterValueType type,
            Object raw
    ) {

        if (raw == null) {
            return null;
        }

        // Ne pas altérer les valeurs textuelles.
        if (type == DashboardFilterValueType.TEXT) {
            return raw.toString();
        }

        String value = raw.toString().trim();

        if (value.isEmpty()) {
            throw new IllegalArgumentException(
                    "Empty value for filter type: " + type
            );
        }

        try {

            return switch (type) {

                case TEXT -> raw.toString();

                case INTEGER ->
                        new BigDecimal(value).intValueExact();

                case LONG ->
                        new BigDecimal(value).longValueExact();

                case DECIMAL ->
                        new BigDecimal(value);

                case FLOAT ->
                        parseFloat(value);

                case DOUBLE ->
                        parseDouble(value);

                case BOOLEAN ->
                        parseBoolean(value);

                case DATE ->
                        parseDate(value);

                case TIME ->
                        LocalTime.parse(value);

                case DATETIME ->
                        parseDateTime(value);

                case OFFSET_TIME ->
                        OffsetTime.parse(value);

                case OFFSET_DATETIME ->
                        OffsetDateTime.parse(
                                value.replace(' ', 'T')
                        );

                case UUID ->
                        java.util.UUID.fromString(value);
            };

        } catch (RuntimeException exception) {

            throw new IllegalArgumentException(
                    "Invalid dashboard filter value '"
                            + value
                            + "' for type "
                            + type,
                    exception
            );
        }
    }

    private static boolean parseBoolean(String value) {

        return switch (value.toLowerCase(Locale.ROOT)) {

            case "true", "1", "yes", "y", "on" -> true;

            case "false", "0", "no", "n", "off" -> false;

            default -> throw new IllegalArgumentException(
                    "Invalid boolean value: " + value
            );
        };
    }

    private static float parseFloat(String value) {

        float result = Float.parseFloat(value);

        if (!Float.isFinite(result)) {
            throw new IllegalArgumentException(
                    "Invalid floating-point value: " + value
            );
        }

        return result;
    }

    private static double parseDouble(String value) {

        double result = Double.parseDouble(value);

        if (!Double.isFinite(result)) {
            throw new IllegalArgumentException(
                    "Invalid floating-point value: " + value
            );
        }

        return result;
    }

    private static LocalDateTime parseDateTime(String value) {
        String normalized = value.trim().replace(' ', 'T');
        if (normalized.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return parseDate(normalized).atStartOfDay();
        }

        List<DateTimeFormatter> formats = List.of(
                DateTimeFormatter.ISO_LOCAL_DATE_TIME,
                DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss").withResolverStyle(ResolverStyle.STRICT),
                DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss").withResolverStyle(ResolverStyle.STRICT),
                DateTimeFormatter.ofPattern("uuuu/MM/dd HH:mm:ss").withResolverStyle(ResolverStyle.STRICT),
                DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss").withResolverStyle(ResolverStyle.STRICT)
        );

        for (DateTimeFormatter format : formats) {
            try {
                return LocalDateTime.parse(normalized, format);
            } catch (java.time.format.DateTimeParseException ignored) {
            }
        }

        throw new IllegalArgumentException("Invalid datetime: " + value);
    }

    private static LocalDate parseDate(String value) {
        List<DateTimeFormatter> formats = List.of(
                DateTimeFormatter.ISO_LOCAL_DATE,
                DateTimeFormatter.ofPattern("uuuu/MM/dd").withResolverStyle(ResolverStyle.STRICT),
                DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT)
        );

        for (DateTimeFormatter format : formats) {
            try {
                return LocalDate.parse(value, format);
            } catch (java.time.format.DateTimeParseException ignored) {
            }
        }

        throw new IllegalArgumentException("Invalid date: " + value);
    }

    public static Object normalize(DashboardFilterValueType type, DashboardFilterOperator operator, Object raw) {
        if (operator == DashboardFilterOperator.IS_EMPTY || operator == DashboardFilterOperator.IS_NOT_EMPTY) {
            return null;
        }

        if (operator == DashboardFilterOperator.BETWEEN
                || operator == DashboardFilterOperator.IN
                || operator == DashboardFilterOperator.NOT_IN) {

            List<?> elements = splitValues(operator, raw);

            if (operator == DashboardFilterOperator.BETWEEN && elements.size() != 2) {
                throw new IllegalArgumentException("BETWEEN requires exactly two values");
            }

            if (elements.isEmpty()) {
                throw new IllegalArgumentException("Filter requires at least one value");
            }

            List<Object> values = new ArrayList<>();

            for (Object element : elements) {
                Object converted = convert(type, element);
                if (converted == null) {
                    throw new IllegalArgumentException("NULL is not allowed in IN or BETWEEN");
                }
                values.add(converted);
            }

            return List.copyOf(values);
        }

        boolean textOperator = operator == DashboardFilterOperator.CONTAINS
                        || operator == DashboardFilterOperator.NOT_CONTAINS
                        || operator == DashboardFilterOperator.STARTS_WITH
                        || operator == DashboardFilterOperator.ENDS_WITH;

        if (textOperator && type != DashboardFilterValueType.TEXT) {
            throw new IllegalArgumentException("Text operator requires a text column");
        }

        if (raw == null && operator != DashboardFilterOperator.EQ && operator != DashboardFilterOperator.NE) {

            throw new IllegalArgumentException("NULL is not allowed for operator " + operator);
        }

        return convert(type, raw);
    }

    private static List<?> splitValues(DashboardFilterOperator operator, Object raw) {

        if (raw instanceof Collection<?> collection) {
            return new ArrayList<>(collection);
        }

        if (!(raw instanceof String text)) {
            throw new IllegalArgumentException("Invalid filter list value");
        }

        if (text.isBlank()) {
            throw new IllegalArgumentException("Empty filter list");
        }

        String separator = operator == DashboardFilterOperator.BETWEEN && text.contains("..")
                        ? "\\.\\."
                        : ",";

        return Arrays.stream(text.split(separator, -1))
                .map(String::trim)
                .toList();
    }
}
