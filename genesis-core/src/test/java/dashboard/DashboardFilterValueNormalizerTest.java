package dashboard;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.labs.genesis.dashboard.model.DashboardFilter;
import org.labs.genesis.dashboard.model.DashboardVisualization;
import org.labs.genesis.dashboard.model.DashboardEnums.StatisticType;
import org.labs.genesis.dashboard.query.DashboardFilterOperator;
import org.labs.genesis.dashboard.query.DashboardFilterValueNormalizer;
import org.labs.genesis.dashboard.query.DashboardFilterValueType;
import org.labs.utils.FileUtils;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.*;
import java.util.Map;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DashboardFilterValueNormalizerTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void convertsNumericValuesExactlyAndRejectsFractionalIntegersAndOverflow() {
        assertEquals(42, DashboardFilterValueNormalizer.convert(DashboardFilterValueType.INTEGER, "42"));
        assertEquals(Long.MAX_VALUE,
                DashboardFilterValueNormalizer.convert(DashboardFilterValueType.LONG, Long.toString(Long.MAX_VALUE)));
        assertEquals(new BigDecimal("12345678901234567890.123400"),
                DashboardFilterValueNormalizer.convert(DashboardFilterValueType.DECIMAL, "12345678901234567890.123400"));
        assertEquals(1.25f, DashboardFilterValueNormalizer.convert(DashboardFilterValueType.FLOAT, "1.25"));
        assertEquals(1.25d, DashboardFilterValueNormalizer.convert(DashboardFilterValueType.DOUBLE, "1.25"));
        assertThrows(IllegalArgumentException.class,
                () -> DashboardFilterValueNormalizer.convert(DashboardFilterValueType.INTEGER, "1.1"));
        assertThrows(IllegalArgumentException.class,
                () -> DashboardFilterValueNormalizer.convert(DashboardFilterValueType.INTEGER, "2147483648"));
        assertThrows(IllegalArgumentException.class,
                () -> DashboardFilterValueNormalizer.convert(DashboardFilterValueType.LONG, "9223372036854775808"));
    }

    @ParameterizedTest
    @CsvSource({"true,true", "false,false", "1,true", "0,false", "yes,true", "no,false"})
    void convertsBooleanAliases(String raw, boolean expected) {
        assertEquals(expected, DashboardFilterValueNormalizer.convert(DashboardFilterValueType.BOOLEAN, raw));
    }

    @Test
    void convertsTemporalAndUuidValuesWithoutDroppingFractionsOrOffsets() {
        assertEquals(LocalDate.of(2026, 12, 21),
                DashboardFilterValueNormalizer.convert(DashboardFilterValueType.DATE, "2026-12-21"));
        assertEquals(LocalTime.of(14, 30),
                DashboardFilterValueNormalizer.convert(DashboardFilterValueType.TIME, "14:30"));
        assertEquals(LocalTime.parse("14:30:00.123456"),
                DashboardFilterValueNormalizer.convert(DashboardFilterValueType.TIME, "14:30:00.123456"));
        assertEquals(LocalDateTime.parse("2026-12-21T14:30:00.123456"),
                DashboardFilterValueNormalizer.convert(DashboardFilterValueType.DATETIME, "2026-12-21 14:30:00.123456"));
        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0),
                DashboardFilterValueNormalizer.convert(DashboardFilterValueType.DATETIME, "2026-01-01"));
        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0),
                DashboardFilterValueNormalizer.convert(DashboardFilterValueType.DATETIME, "2026-01-01T00:00:00"));
        assertEquals(LocalDateTime.of(2026, 1, 1, 10, 30),
                DashboardFilterValueNormalizer.convert(DashboardFilterValueType.DATETIME, "2026-01-01T10:30:00"));
        assertEquals(LocalDateTime.of(2026, 1, 1, 10, 30),
                DashboardFilterValueNormalizer.convert(DashboardFilterValueType.DATETIME, "2026-01-01 10:30:00"));
        assertEquals(OffsetTime.parse("14:30:00.123456+03:00"),
                DashboardFilterValueNormalizer.convert(DashboardFilterValueType.OFFSET_TIME, "14:30:00.123456+03:00"));
        assertEquals(OffsetDateTime.parse("2026-12-21T14:30:00.123456+03:00"),
                DashboardFilterValueNormalizer.convert(DashboardFilterValueType.OFFSET_DATETIME, "2026-12-21T14:30:00.123456+03:00"));
        UUID id = UUID.randomUUID();
        assertEquals(id, DashboardFilterValueNormalizer.convert(DashboardFilterValueType.UUID, id.toString()));
    }

    @Test
    void preservesTextExactlyIncludingLeadingZeroesSpacesEmptyAndLiteralNull() {
        assertEquals("001", DashboardFilterValueNormalizer.normalize(
                DashboardFilterValueType.TEXT, DashboardFilterOperator.EQ, "001"));
        assertEquals("  ", DashboardFilterValueNormalizer.normalize(
                DashboardFilterValueType.TEXT, DashboardFilterOperator.EQ, "  "));
        assertEquals("", DashboardFilterValueNormalizer.normalize(
                DashboardFilterValueType.TEXT, DashboardFilterOperator.EQ, ""));
        assertNull(DashboardFilterValueNormalizer.normalize(
                DashboardFilterValueType.TEXT, DashboardFilterOperator.EQ, null));
        assertEquals("NULL", DashboardFilterValueNormalizer.normalize(
                DashboardFilterValueType.TEXT, DashboardFilterOperator.EQ, "NULL"));
    }

    @Test
    void normalizesInNotInBetweenAndLegacyDelimitedLists() {
        assertEquals(List.of(2, 42), DashboardFilterValueNormalizer.normalize(
                DashboardFilterValueType.INTEGER, DashboardFilterOperator.IN, List.of(2, 42)));
        assertEquals(List.of(2, 42), DashboardFilterValueNormalizer.normalize(
                DashboardFilterValueType.INTEGER, DashboardFilterOperator.NOT_IN, "2,42"));
        assertEquals(List.of(10, 42), DashboardFilterValueNormalizer.normalize(
                DashboardFilterValueType.INTEGER, DashboardFilterOperator.BETWEEN, "10..42"));
        assertEquals(List.of(10, 42), DashboardFilterValueNormalizer.normalize(
                DashboardFilterValueType.INTEGER, DashboardFilterOperator.BETWEEN, "10,42"));
        assertEquals(List.of(new BigDecimal("1.20"), new BigDecimal("2.30")),
                DashboardFilterValueNormalizer.normalize(DashboardFilterValueType.DECIMAL,
                        DashboardFilterOperator.IN, List.of(new BigDecimal("1.20"), new BigDecimal("2.30"))));
        assertThrows(IllegalArgumentException.class, () -> DashboardFilterValueNormalizer.normalize(
                DashboardFilterValueType.INTEGER, DashboardFilterOperator.IN, "2,nope"));
        assertThrows(IllegalArgumentException.class, () -> DashboardFilterValueNormalizer.normalize(
                DashboardFilterValueType.INTEGER, DashboardFilterOperator.IN, ""));
        assertThrows(IllegalArgumentException.class, () -> DashboardFilterValueNormalizer.normalize(
                DashboardFilterValueType.INTEGER, DashboardFilterOperator.BETWEEN, "1"));
    }

    @Test
    void rejectsInvalidDatesTimesBooleansAndOperatorsExplicitly() {
        assertThrows(IllegalArgumentException.class,
                () -> DashboardFilterValueNormalizer.convert(DashboardFilterValueType.DATE, "2026-02-30"));
        assertThrows(IllegalArgumentException.class,
                () -> DashboardFilterValueNormalizer.convert(DashboardFilterValueType.TIME, "25:61"));
        assertThrows(IllegalArgumentException.class,
                () -> DashboardFilterValueNormalizer.convert(DashboardFilterValueType.BOOLEAN, "perhaps"));
        assertThrows(IllegalArgumentException.class, () -> DashboardFilterOperator.parse("unknown operator"));
    }

    @Test
    void retainsBigDecimalPrecisionWhenJsonDeserializationUsesBigDecimal() throws Exception {
        ObjectMapper mapper = new ObjectMapper()
                .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);
        BigDecimal value = mapper.readValue("0.123456789012345678901234567890", BigDecimal.class);
        assertEquals(new BigDecimal("0.123456789012345678901234567890"),
                DashboardFilterValueNormalizer.convert(DashboardFilterValueType.DECIMAL, value));
    }

    @Test
    void defaultGenericJsonDeserializationMustNotLoseDecimalPrecision() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        Object raw = mapper.readValue(
                "{\"columnName\":\"sale.amount\",\"operator\":\"=\",\"value\":0.123456789012345678901234567890}",
                DashboardFilter.class
        ).getValue();

        assertInstanceOf(BigDecimal.class, raw);
        assertEquals(new BigDecimal("0.123456789012345678901234567890"),
                DashboardFilterValueNormalizer.convert(DashboardFilterValueType.DECIMAL, raw));
    }

    @Test
    void filterValuesPreserveJsonTypesAndPrecisionThroughFileUtils() throws Exception {
        String json = """
                {
                  "columnName":"sale.amount",
                  "operator":"in",
                  "value":[
                    0.123456789012345678901234567890,
                    -0.123456789012345678901234567890,
                    1.234567890123456789e-20,
                    7,
                    9223372036854775807,
                    "001",
                    "",
                    "  ",
                    true,
                    false,
                    null
                  ]
                }
                """;
        Path config = temporaryDirectory.resolve("filter.json");
        Files.writeString(config, json);

        DashboardFilter filter = FileUtils.fromJson(DashboardFilter.class, config.toString());
        List<?> values = assertInstanceOf(List.class, filter.getValue());
        assertEquals(new BigDecimal("0.123456789012345678901234567890"), values.get(0));
        assertEquals(new BigDecimal("-0.123456789012345678901234567890"), values.get(1));
        assertEquals(new BigDecimal("1.234567890123456789e-20"), values.get(2));
        assertEquals(7, values.get(3));
        assertInstanceOf(Long.class, values.get(4));
        assertEquals("001", values.get(5));
        assertEquals("", values.get(6));
        assertEquals("  ", values.get(7));
        assertEquals(Boolean.TRUE, values.get(8));
        assertEquals(Boolean.FALSE, values.get(9));
        assertNull(values.get(10));

        Map<?, ?> unrelatedObject = FileUtils.fromJson(Map.class, config.toString());
        assertInstanceOf(List.class, unrelatedObject.get("value"));
        assertInstanceOf(Double.class, ((List<?>) unrelatedObject.get("value")).getFirst());
    }

    @Test
    void betweenAndDashboardConfigurationRoundTripsPreserveExactDecimalValues() throws Exception {
        String json = """
                {
                  "type":"TABLE",
                  "queryOptions":{
                    "filters":[
                      {
                        "columnName":"sale.amount",
                        "operator":"between",
                        "value":[
                          0.123456789012345678901234567890,
                          0.987654321098765432109876543210
                        ]
                      }
                    ]
                  }
                }
                """;
        Path configPath = temporaryDirectory.resolve("round-trip-dashboard.json");
        Files.writeString(configPath, json);

        DashboardVisualization configuration =
                FileUtils.fromJson(DashboardVisualization.class, configPath.toString());
        DashboardFilter filter = (DashboardFilter) configuration.getQueryOptions().getFilters().getFirst();
        assertEquals(List.of(
                        new BigDecimal("0.123456789012345678901234567890"),
                        new BigDecimal("0.987654321098765432109876543210")),
                filter.getValue());

        ObjectMapper mapper = new ObjectMapper();
        DashboardVisualization roundTripped = mapper.readValue(
                mapper.writeValueAsString(configuration), DashboardVisualization.class);
        DashboardFilter roundTrippedFilter =
                (DashboardFilter) roundTripped.getQueryOptions().getFilters().getFirst();
        assertEquals(filter.getValue(), roundTrippedFilter.getValue());
        assertInstanceOf(BigDecimal.class, ((List<?>) roundTrippedFilter.getValue()).getFirst());
    }

    @Test
    void fileUtilsLoadsDashboardFilterNodesWithoutTypeMetadata() throws Exception {
        Path configPath = temporaryDirectory.resolve("complete-dashboard.json");
        Files.writeString(configPath, """
                {
                  "type":"TABLE",
                  "queryOptions":{
                    "filters":[
                      {
                        "columnName":"sale.amount",
                        "operator":"between",
                        "value":[
                          0.123456789012345678901234567890,
                          0.987654321098765432109876543210
                        ]
                      }
                    ]
                  }
                }
                """);

        DashboardVisualization configuration =
                FileUtils.fromJson(DashboardVisualization.class, configPath.toString());
        DashboardFilter filter = (DashboardFilter) configuration.getQueryOptions().getFilters().getFirst();
        assertEquals(List.of(
                        new BigDecimal("0.123456789012345678901234567890"),
                        new BigDecimal("0.987654321098765432109876543210")),
                filter.getValue());
    }

    @Test
    void fileUtilsDoesNotChangeGenericDecimalDeserializationForUnrelatedObjects() throws IOException {
        Path config = temporaryDirectory.resolve("unrelated.json");
        Files.writeString(config, "{\"value\":0.123456789012345678901234567890}");

        Map<?, ?> value = FileUtils.fromJson(Map.class, config.toString());

        assertInstanceOf(Double.class, value.get("value"));
    }

    @Test
    void rejectsInvalidDateTimeValuesAndAcceptsDateTimeLists() {
        for (String invalid : List.of("2026-02-30", "abc")) {
            assertThrows(IllegalArgumentException.class,
                    () -> DashboardFilterValueNormalizer.convert(DashboardFilterValueType.DATETIME, invalid));
        }

        List<?> between = (List<?>) DashboardFilterValueNormalizer.normalize(
                DashboardFilterValueType.DATETIME,
                DashboardFilterOperator.BETWEEN,
                List.of("2026-01-01", "2026-01-02T10:30:00")
        );
        assertEquals(List.of(
                LocalDateTime.of(2026, 1, 1, 0, 0),
                LocalDateTime.of(2026, 1, 2, 10, 30)
        ), between);

        List<?> in = (List<?>) DashboardFilterValueNormalizer.normalize(
                DashboardFilterValueType.DATETIME,
                DashboardFilterOperator.IN,
                List.of("2026-01-01", "2026-01-01 10:30:00")
        );
        assertEquals(List.of(
                LocalDateTime.of(2026, 1, 1, 0, 0),
                LocalDateTime.of(2026, 1, 1, 10, 30)
        ), in);
    }

    @Test
    void countAggregatesUseLongAndNumericAggregatesUseExactDecimalTypes() {
        assertEquals(DashboardFilterValueType.LONG,
                DashboardFilterValueNormalizer.resolveType(null, StatisticType.COUNT));
        assertEquals(DashboardFilterValueType.LONG,
                DashboardFilterValueNormalizer.resolveType(null, StatisticType.COUNT_DISTINCT));
        assertEquals(DashboardFilterValueType.DECIMAL,
                DashboardFilterValueNormalizer.resolveType(jdbcColumn(java.sql.Types.INTEGER, "INTEGER"), StatisticType.AVG));
        assertEquals(DashboardFilterValueType.DECIMAL,
                DashboardFilterValueNormalizer.resolveType(jdbcColumn(java.sql.Types.NUMERIC, "NUMERIC"), StatisticType.SUM));
        assertEquals(DashboardFilterValueType.DATE,
                DashboardFilterValueNormalizer.resolveType(jdbcColumn(java.sql.Types.DATE, "DATE"), StatisticType.MIN));
        assertEquals(DashboardFilterValueType.DATETIME,
                DashboardFilterValueNormalizer.resolveType(jdbcColumn(java.sql.Types.TIMESTAMP, "TIMESTAMP"), StatisticType.MAX));
    }

    @Test
    void legacyMetadataWithoutJdbcCodesUsesExistingCrudTypeFlags() {
        var legacyText = new org.labs.genesis.connexion.model.ColumnMetadata();
        legacyText.setName("label");
        legacyText.setType("java.lang.String");
        legacyText.setText(true);
        assertEquals(DashboardFilterValueType.TEXT,
                DashboardFilterValueNormalizer.resolveType(legacyText, StatisticType.NONE));

        var legacyInteger = new org.labs.genesis.connexion.model.ColumnMetadata();
        legacyInteger.setName("id");
        legacyInteger.setType("java.lang.Integer");
        legacyInteger.setNumeric(true);
        assertEquals(DashboardFilterValueType.INTEGER,
                DashboardFilterValueNormalizer.resolveType(legacyInteger, StatisticType.NONE));
    }

    private static org.labs.genesis.connexion.model.ColumnMetadata jdbcColumn(int code, String name) {
        var column = new org.labs.genesis.connexion.model.ColumnMetadata();
        column.setJdbcDataType(code);
        column.setJdbcTypeName(name);
        return column;
    }
}
