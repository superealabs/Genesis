package dashboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.jooq.SQLDialect;
import org.jooq.Select;
import org.jooq.impl.DSL;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.labs.genesis.config.Constantes;
import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.TableReference;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.dashboard.model.*;
import org.labs.genesis.dashboard.query.DashboardFilterOperator;
import org.labs.genesis.dashboard.query.DashboardFilterValueType;
import org.labs.genesis.dashboard.query.DashboardQueryBuilder;
import org.labs.genesis.dashboard.query.DashboardQueryPlan;
import org.labs.genesis.dashboard.technology.springmvc.query.SpringMvcDashboardQueryRenderer;
import org.labs.genesis.dashboard.technology.springmvc.query.SpringMvcRenderedQuery;
import org.labs.genesis.forms.renderer.provider.JooqDashboardQueryRenderer;
import org.labs.utils.FileUtils;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.time.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.labs.genesis.dashboard.model.DashboardEnums.*;

@Tag("postgresql")
@EnabledIfEnvironmentVariable(named = "GENESIS_TEST_POSTGRES_URL", matches = ".+")
class PostgreSqlTypedFiltersIntegrationTest {
    private Connection connection;
    private String schema;
    private TableMetadata sale;

    @TempDir
    Path temporaryDirectory;

    @BeforeEach
    void createIsolatedFixture() throws Exception {
        String url = System.getenv("GENESIS_TEST_POSTGRES_URL");
        assertTrue(url.matches("jdbc:postgresql:.*/genesis_pr323_validation(?:\\?.*)?"),
                "Typed-filter tests may only connect to genesis_pr323_validation");
        connection = DriverManager.getConnection(url, System.getenv("GENESIS_TEST_POSTGRES_USER"),
                System.getenv("GENESIS_TEST_POSTGRES_PASSWORD"));
        assertEquals("genesis_pr323_validation", connection.getCatalog());
        connection.setAutoCommit(false);
        schema = "genesis_issue283_" + UUID.randomUUID().toString().replace("-", "");
        execute("CREATE SCHEMA \"" + schema + "\"");
        execute("SET LOCAL search_path TO \"" + schema + "\"");
        execute("CREATE TABLE vente ("
                + "id integer PRIMARY KEY, amount numeric(38,30), sale_date date, sale_time time(6), "
                + "created_at timestamp(6), active boolean, label text NULL)");
        execute("INSERT INTO vente VALUES "
                + "(2, 1.10000000, DATE '2026-01-02', TIME '08:00:00.123456', TIMESTAMP '2026-01-02 08:00:00.123456', true, '001'), "
                + "(10, 2.20000000, DATE '2026-02-03', TIME '09:00:00.654321', TIMESTAMP '2026-02-03 09:00:00.654321', false, 'alpha%_!omega'), "
                + "(42, 0.123456789012345678901234567890, DATE '2026-03-04', TIME '10:00:00.987654', TIMESTAMP '2026-03-04 10:00:00.987654', true, NULL)");
        sale = loadMetadata();
        assertEquals(Types.INTEGER, sale.getColumns()[0].getJdbcDataType());
        assertEquals("int4", sale.getColumns()[0].getJdbcTypeName());
        assertEquals(Types.NUMERIC, sale.getColumns()[1].getJdbcDataType());
    }

    @AfterEach
    void rollbackFixture() throws SQLException {
        if (connection != null) {
            try {
                connection.rollback();
            } finally {
                connection.close();
            }
        }
    }

    private void execute(String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private TableMetadata loadMetadata() throws SQLException {
        TableMetadata table = new TableMetadata();
        table.setTableName("vente");
        table.setConnectionCatalog(connection.getCatalog());
        table.setTableReference(new TableReference(connection.getCatalog(), schema, "vente"));
        List<ColumnMetadata> columns = new ArrayList<>();
        try (ResultSet rows = connection.getMetaData().getColumns(connection.getCatalog(), schema, "vente", null)) {
            while (rows.next()) {
                ColumnMetadata column = new ColumnMetadata();
                column.setName(rows.getString("COLUMN_NAME"));
                column.setReferencedColumn(rows.getString("COLUMN_NAME"));
                column.setJdbcDataType(rows.getInt("DATA_TYPE"));
                column.setJdbcTypeName(rows.getString("TYPE_NAME"));
                column.setColumnType(rows.getString("TYPE_NAME"));
                column.setNullable("YES".equals(rows.getString("IS_NULLABLE")));
                int jdbcType = column.getJdbcDataType();
                column.setNumeric(jdbcType == Types.TINYINT || jdbcType == Types.SMALLINT
                        || jdbcType == Types.INTEGER || jdbcType == Types.BIGINT
                        || jdbcType == Types.REAL || jdbcType == Types.FLOAT
                        || jdbcType == Types.DOUBLE || jdbcType == Types.NUMERIC
                        || jdbcType == Types.DECIMAL);
                column.setNumericWithPrecision(jdbcType == Types.NUMERIC || jdbcType == Types.DECIMAL);
                column.setText(jdbcType == Types.CHAR || jdbcType == Types.VARCHAR
                        || jdbcType == Types.LONGVARCHAR || jdbcType == Types.NCHAR
                        || jdbcType == Types.NVARCHAR || jdbcType == Types.LONGNVARCHAR);
                column.setDate(jdbcType == Types.DATE);
                column.setTime(jdbcType == Types.TIME || jdbcType == Types.TIME_WITH_TIMEZONE);
                column.setDateTime(jdbcType == Types.TIMESTAMP || jdbcType == Types.TIMESTAMP_WITH_TIMEZONE);
                columns.add(column);
            }
        }
        table.setColumns(columns.toArray(ColumnMetadata[]::new));
        return table;
    }

    @ParameterizedTest
    @ValueSource(strings = {"spring", "jooq"})
    void executesTypedIntegerDecimalAndCollectionFilters(String engine) throws Exception {
        assertEquals(List.of(42), ids(engine, filter("id", ">", "10")));
        assertEquals(List.of(10, 42), ids(engine, filter("id", ">=", "10")));
        assertEquals(List.of(2, 42), ids(engine, filter("id", "in", List.of(2, 42))));
        assertEquals(List.of(10, 42), ids(engine, filter("id", "between", List.of(10, 42))));
        assertEquals(List.of(10), ids(engine, filter("amount", "=", "2.20000000")));
        assertEquals(List.of(10), ids(engine, filter("label", "contains", "%_!")));
        assertEquals(List.of(10), ids(engine, filter("label", "starts with", "alpha%_!")));
        assertEquals(List.of(10), ids(engine, filter("label", "ends with", "%_!omega")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"spring", "jooq"})
    void executesHighPrecisionDecimalFilterDeserializedFromJson(String engine) throws Exception {
        BigDecimal exact = new BigDecimal("0.123456789012345678901234567890");
        DashboardFilter filter = new ObjectMapper().readValue(
                "{\"columnName\":\"vente.amount\",\"operator\":\"=\",\"value\":"
                        + exact.toPlainString() + "}",
                DashboardFilter.class);
        DashboardVisualization visualization = visualization();
        visualization.getQueryOptions().getFilters().add(filter);
        DashboardQueryPlan plan = DashboardQueryBuilder.build(visualization, sale, List.of(sale));
        DashboardFilter normalized = (DashboardFilter) plan.getOptions().getFilters().getFirst();
        assertInstanceOf(BigDecimal.class, normalized.getValue());
        assertEquals(exact, normalized.getValue());

        if ("spring".equals(engine)) {
            SpringMvcRenderedQuery rendered = SpringMvcDashboardQueryRenderer.render(plan);
            assertInstanceOf(BigDecimal.class, rendered.getParameters().getFirst());
            assertEquals(exact, rendered.getParameters().getFirst());
        } else {
            Select<?> query = new JooqDashboardQueryRenderer(connection, DSL.using(SQLDialect.POSTGRES))
                    .render(plan);
            assertTrue(query.getBindValues().stream().anyMatch(BigDecimal.class::isInstance));
            assertEquals(exact, query.getBindValues().stream()
                    .filter(BigDecimal.class::isInstance).findFirst().orElseThrow());
        }

        assertEquals(List.of(42), execute(engine, plan).rows().stream()
                .map(row -> ((Number) row.getFirst()).intValue())
                .toList());
    }

    @ParameterizedTest
    @ValueSource(strings = {"spring", "jooq"})
    void executesNestedHighPrecisionFiltersFromCompleteDashboardJson(String engine) throws Exception {
        String json = """
                {
                  "type":"TABLE",
                  "dataSource":{"name":"vente","type":"TABLE"},
                  "fields":[
                    {"key":"id","columnName":"vente.id","role":"COLUMN"}
                  ],
                  "queryOptions":{
                    "filters":[
                      {
                        "operator":"OR",
                        "relationToPrevious":"AND",
                        "children":[
                          {
                            "columnName":"vente.id",
                            "operator":"=",
                            "value":42,
                            "relationToPrevious":"AND"
                          },
                          {
                            "operator":"AND",
                            "relationToPrevious":"OR",
                            "children":[
                              {
                                "columnName":"vente.id",
                                "operator":"=",
                                "value":10,
                                "relationToPrevious":"AND"
                              },
                              {
                                "columnName":"vente.active",
                                "operator":"=",
                                "value":false,
                                "relationToPrevious":"AND"
                              }
                            ]
                          }
                        ]
                      },
                      {
                        "columnName":"vente.amount",
                        "operator":"=",
                        "value":0.123456789012345678901234567890,
                        "relationToPrevious":"AND"
                      }
                    ]
                  }
                }
                """;
        Path configPath = temporaryDirectory.resolve("complete-dashboard.json");
        Files.writeString(configPath, json);

        DashboardVisualization dashboard =
                FileUtils.fromJson(DashboardVisualization.class, configPath.toString());
        DashboardFilterGroup outer = assertInstanceOf(
                DashboardFilterGroup.class, dashboard.getQueryOptions().getFilters().getFirst());
        DashboardFilterGroup nested = assertInstanceOf(DashboardFilterGroup.class, outer.getChildren().get(1));
        assertEquals(DashboardLogicalOperator.OR, outer.getOperator());
        assertEquals(DashboardLogicalOperator.AND, nested.getOperator());

        DashboardQueryPlan plan = DashboardQueryBuilder.build(dashboard, sale, List.of(sale));
        DashboardFilterGroup normalizedOuter = assertInstanceOf(
                DashboardFilterGroup.class, plan.getOptions().getFilters().getFirst());
        DashboardFilterGroup normalizedNested =
                assertInstanceOf(DashboardFilterGroup.class, normalizedOuter.getChildren().get(1));
        DashboardFilter decimal = (DashboardFilter) plan.getOptions().getFilters().get(1);
        assertInstanceOf(BigDecimal.class, decimal.getValue());
        assertEquals(new BigDecimal("0.123456789012345678901234567890"), decimal.getValue());
        assertInstanceOf(Boolean.class, ((DashboardFilter) normalizedNested.getChildren().get(1)).getValue());

        assertEquals(List.of(42), execute(engine, plan).rows().stream()
                .map(row -> ((Number) row.getFirst()).intValue())
                .toList());
    }

    @ParameterizedTest
    @ValueSource(strings = {"spring", "jooq"})
    void executesTemporalBooleanTextAndNullFilters(String engine) throws Exception {
        assertEquals(List.of(10), ids(engine, filter("sale_date", "=", LocalDate.of(2026, 2, 3))));
        assertEquals(List.of(10), ids(engine, filter("sale_time", "=", LocalTime.parse("09:00:00.654321"))));
        assertEquals(List.of(42), ids(engine, filter("created_at", "=", LocalDateTime.parse("2026-03-04T10:00:00.987654"))));
        assertEquals(List.of(2, 42), ids(engine, filter("active", "=", true)));
        assertEquals(List.of(2), ids(engine, filter("label", "=", "001")));
        assertEquals(List.of(42), ids(engine, filter("label", "is", null)));
        assertEquals(List.of(42), ids(engine, filter("label", "is empty", null)));
        assertEquals(List.of(), ids(engine, filter("amount", "is empty", null)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"spring", "jooq"})
    void executesNestedAndOrGroupsAndExactAggregateHaving(String engine) throws Exception {
        DashboardVisualization grouped = visualization();
        DashboardFilterGroup inner = new DashboardFilterGroup();
        inner.setOperator(DashboardLogicalOperator.AND);
        inner.addChild(new DashboardFilter("id", "=", "10", DashboardLogicalOperator.AND));
        inner.addChild(new DashboardFilter("active", "is", "false", DashboardLogicalOperator.AND));
        DashboardFilterGroup outer = new DashboardFilterGroup();
        outer.setOperator(DashboardLogicalOperator.OR);
        outer.addChild(new DashboardFilter("id", "=", "2", DashboardLogicalOperator.AND));
        outer.addChild(inner);
        grouped.getQueryOptions().getFilters().add(outer);
        DashboardQueryPlan groupedPlan = DashboardQueryBuilder.build(grouped, sale, List.of(sale));
        assertEquals(List.of(2, 10), execute(engine, groupedPlan).rows().stream()
                .map(row -> ((Number) row.getFirst()).intValue())
                .sorted()
                .toList());

        DashboardVisualization aggregate = new DashboardVisualization();
        aggregate.setType(DashboardVisualizationType.KPI);
        aggregate.setDataSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        DashboardField count = new DashboardField("labelCount", "label", DashboardFieldRole.MEASURE);
        count.setStatistic(StatisticType.COUNT);
        aggregate.getFields().add(count);
        aggregate.getQueryOptions().getFilters().add(
                new DashboardFilter("labelCount", ">", "1", DashboardLogicalOperator.AND));
        DashboardQueryPlan countPlan = DashboardQueryBuilder.build(aggregate, sale, List.of(sale));
        DashboardFilter countFilter = (DashboardFilter) countPlan.getOptions().getFilters().getFirst();
        assertEquals(DashboardFilterValueType.LONG, countFilter.getNormalizedType());
        assertEquals(1L, countFilter.getValue());
        ExecutedResult countResult = execute(engine, countPlan);
        assertEquals(1, countResult.rows().size());
        assertEquals(2L, ((Number) countResult.rows().getFirst().getFirst()).longValue());

        DashboardVisualization average = new DashboardVisualization();
        average.setType(DashboardVisualizationType.KPI);
        average.setDataSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        DashboardField avgId = new DashboardField("averageId", "id", DashboardFieldRole.MEASURE);
        avgId.setStatistic(StatisticType.AVG);
        average.getFields().add(avgId);
        average.getQueryOptions().getFilters().add(
                new DashboardFilter("averageId", ">", "17.5", DashboardLogicalOperator.AND));
        DashboardQueryPlan averagePlan = DashboardQueryBuilder.build(average, sale, List.of(sale));
        DashboardFilter avgFilter = (DashboardFilter) averagePlan.getOptions().getFilters().getFirst();
        assertEquals(DashboardFilterValueType.DECIMAL, avgFilter.getNormalizedType());
        assertEquals(new BigDecimal("17.5"), avgFilter.getValue());
        ExecutedResult avgResult = execute(engine, averagePlan);
        assertEquals(1, avgResult.rows().size());
        assertEquals(new BigDecimal("18.0000000000000000"),
                new BigDecimal(avgResult.rows().getFirst().getFirst().toString()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"spring", "jooq"})
    void invalidDateFailsBeforeAnySqlExecution(String engine) {
        DashboardVisualization visualization = visualization();
        visualization.getQueryOptions().getFilters().add(
                new DashboardFilter("sale_date", "=", "2026-02-30", DashboardLogicalOperator.AND));
        assertThrows(IllegalArgumentException.class,
                () -> DashboardQueryBuilder.build(visualization, sale, List.of(sale)));
    }

    private List<Integer> ids(String engine, DashboardFilter filter) throws Exception {
        DashboardVisualization visualization = visualization();
        visualization.getQueryOptions().getFilters().add(filter);
        DashboardQueryPlan plan = DashboardQueryBuilder.build(visualization, sale, List.of(sale));
        assertNotNull(((DashboardFilter) plan.getOptions().getFilters().getFirst()).getNormalizedType());
        return execute(engine, plan).rows().stream()
                .map(row -> ((Number) row.getFirst()).intValue())
                .sorted()
                .toList();
    }

    private DashboardFilter filter(String column, String operator, Object value) {
        return new DashboardFilter("vente." + column, operator, value, DashboardLogicalOperator.AND);
    }

    private DashboardVisualization visualization() {
        DashboardVisualization visualization = new DashboardVisualization();
        visualization.setType(DashboardVisualizationType.TABLE);
        visualization.setDataSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        visualization.getFields().add(new DashboardField("id", "vente.id", DashboardFieldRole.COLUMN));
        return visualization;
    }

    private ExecutedResult execute(String engine, DashboardQueryPlan plan) throws Exception {
        if ("spring".equals(engine)) {
            SpringMvcRenderedQuery rendered = SpringMvcDashboardQueryRenderer.render(plan);
            System.out.println("Spring MVC typed filter SQL: " + rendered.getSql());
            assertEquals(expectedBindTypes(plan, false),
                    rendered.getParameters().stream().map(Object::getClass).toList());
            try (PreparedStatement statement = connection.prepareStatement(rendered.getSql().replaceAll("\\?\\d+", "?"))) {
                List<Object> params = rendered.getParameters();
                for (int i = 0; i < params.size(); i++) {
                    Object value = params.get(i);
                    assertNotNull(value);
                    System.out.println("Spring MVC bind " + (i + 1) + ": " + value.getClass().getName() + " = " + value);
                    statement.setObject(i + 1, value);
                }
                try (ResultSet rows = statement.executeQuery()) {
                    List<List<Object>> values = new ArrayList<>();
                    while (rows.next()) {
                        List<Object> row = new ArrayList<>();
                        for (int i = 1; i <= rows.getMetaData().getColumnCount(); i++) row.add(rows.getObject(i));
                        values.add(row);
                    }
                    return new ExecutedResult(values);
                }
            }
        }

        var dsl = DSL.using(connection, SQLDialect.POSTGRES);
        Select<?> query = new JooqDashboardQueryRenderer(connection, dsl).render(plan);
        System.out.println("jOOQ typed filter SQL: " + query.getSQL());
        assertEquals(expectedBindTypes(plan, true),
                query.getBindValues().stream().map(Object::getClass).toList());
        for (Object value : query.getBindValues()) {
            System.out.println("jOOQ bind: " + (value == null ? "null" : value.getClass().getName()) + " = " + value);
        }
        var result = dsl.fetch(query);
        List<List<Object>> values = result.stream()
                .map(record -> java.util.stream.IntStream.range(0, record.size()).mapToObj(record::get).toList())
                .toList();
        return new ExecutedResult(values);
    }

    private List<Class<?>> expectedBindTypes(DashboardQueryPlan plan, boolean emptyTextIsBound) {
        List<Class<?>> types = new ArrayList<>();
        if (plan.getOptions() != null && plan.getOptions().getFilters() != null) {
            plan.getOptions().getFilters().forEach(node -> collectBindTypes(node, types, emptyTextIsBound));
        }
        return types;
    }

    private void collectBindTypes(DashboardFilterNode node, List<Class<?>> types, boolean emptyTextIsBound) {
        if (node instanceof DashboardFilter filter) {
            DashboardFilterOperator operator = DashboardFilterOperator.parse(filter.getOperator());
            if (filter.getValue() instanceof List<?> values) {
                values.stream().map(Object::getClass).forEach(types::add);
            } else if (filter.getValue() != null) {
                types.add(filter.getValue().getClass());
            } else if (operator == DashboardFilterOperator.IS_EMPTY
                    && emptyTextIsBound
                    && filter.getNormalizedType() == DashboardFilterValueType.TEXT
            ) {
                types.add(String.class);
            }
        } else if (node instanceof DashboardFilterGroup group && group.getChildren() != null) {
            group.getChildren().forEach(child -> collectBindTypes(child, types, emptyTextIsBound));
        }
    }

    private record ExecutedResult(List<List<Object>> rows) {
    }
}
