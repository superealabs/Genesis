package dashboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.jooq.SQLDialect;
import org.jooq.Select;
import org.jooq.impl.DSL;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.labs.genesis.config.Constantes;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.TableReference;
import org.labs.genesis.dashboard.model.DashboardDataSource;
import org.labs.genesis.dashboard.model.DashboardFilter;
import org.labs.genesis.dashboard.model.DashboardSort;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardJoinType;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardLogicalOperator;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardSortDirection;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardSourceType;
import org.labs.genesis.dashboard.model.DashboardEnums.StatisticType;
import org.labs.genesis.dashboard.query.DashboardJoin;
import org.labs.genesis.dashboard.query.DashboardJoinCondition;
import org.labs.genesis.dashboard.query.DashboardQueryPlan;
import org.labs.genesis.dashboard.query.DashboardQuerySelection;
import org.labs.genesis.dashboard.query.DashboardSelectionAliases;
import org.labs.genesis.dashboard.query.DashboardStatisticExpression;
import org.labs.genesis.dashboard.query.DashboardFilterValueType;
import org.labs.genesis.dashboard.technology.springmvc.query.SpringMvcDashboardQueryRenderer;
import org.labs.genesis.dashboard.technology.springmvc.query.SpringMvcRenderedQuery;
import org.labs.genesis.forms.renderer.provider.JooqDashboardQueryRenderer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.labs.genesis.dashboard.model.DashboardEnums.*;

@Tag("postgresql")
@EnabledIfEnvironmentVariable(named = "GENESIS_TEST_POSTGRES_URL", matches = ".+")
class PostgreSqlSelectionAliasesIntegrationTest {
    private Connection connection;
    private String schema;

    @BeforeEach
    void createIsolatedFixture() throws Exception {
        String url = System.getenv("GENESIS_TEST_POSTGRES_URL");
        assertTrue(url.matches("jdbc:postgresql:.*/genesis_pr323_validation(?:\\?.*)?"),
                "Selection alias integration tests may only connect to genesis_pr323_validation");
        connection = DriverManager.getConnection(url, System.getenv("GENESIS_TEST_POSTGRES_USER"),
                System.getenv("GENESIS_TEST_POSTGRES_PASSWORD"));
        assertEquals("genesis_pr323_validation", connection.getCatalog());
        connection.setAutoCommit(false);
        schema = "genesis_issue282_" + UUID.randomUUID().toString().replace("-", "");
        execute("CREATE SCHEMA \"" + schema + "\"");
        execute("SET LOCAL search_path TO \"" + schema + "\"");
        execute("CREATE TABLE client (id integer PRIMARY KEY)");
        execute("CREATE TABLE vente (id integer PRIMARY KEY, client_id integer NULL REFERENCES client(id), montant numeric NOT NULL)");
        execute("INSERT INTO client VALUES (1)");
        execute("INSERT INTO vente VALUES (42, 1, 100)");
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

    private TableReference reference(String table) throws SQLException {
        return new TableReference(connection.getCatalog(), schema, table);
    }

    private DashboardQueryPlan joinedPlan() throws SQLException {
        DashboardQueryPlan plan = basePlan();
        plan.getSelections().add(selection("id", "vente.id"));
        plan.getSelections().add(selection("id", "client.id"));
        DashboardJoin join = new DashboardJoin();
        join.setTable("client");
        join.setTableReference(reference("client"));
        join.setType(DashboardJoinType.LEFT);
        join.getConditions().add(new DashboardJoinCondition("vente", "client_id", "client", "id"));
        plan.getJoins().add(join);
        DashboardSelectionAliases.assign(plan);
        return plan;
    }

    private DashboardQueryPlan basePlan() throws SQLException {
        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.setDatabaseId(Constantes.PostgreSQL_ID);
        plan.setSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        plan.setSourceReference(reference("vente"));
        return plan;
    }

    private static DashboardQuerySelection selection(String key, String column) {
        DashboardQuerySelection selection = new DashboardQuerySelection();
        selection.setKey(key);
        selection.setColumnName(column);
        return selection;
    }

    @ParameterizedTest
    @ValueSource(strings = {"spring", "jooq"})
    void executesHomonymousColumnsAndProducesSeparateJsonKeys(String engine) throws Exception {
        DashboardQueryPlan plan = joinedPlan();
        List<String> aliases = plan.getSelections().stream().map(DashboardQuerySelection::getAlias).toList();
        assertEquals(2, aliases.stream().distinct().count());

        ExecutedQuery result = executeQuery(engine, plan);
        assertEquals(aliases, result.columnLabels());
        assertEquals(1, result.rows().size());
        List<Object> values = result.rows().getFirst();
        Object saleId = values.get(0);
        Object clientId = values.get(1);
            assertEquals(42, ((Number) saleId).intValue());
            assertEquals(1, ((Number) clientId).intValue());

            Map<String, Object> output = new LinkedHashMap<>();
            output.put(aliases.get(0), saleId);
            output.put(aliases.get(1), clientId);
            assertEquals("{\"" + aliases.get(0) + "\":42,\"" + aliases.get(1) + "\":1}",
                    new ObjectMapper().writeValueAsString(output));
    }

    @ParameterizedTest
    @ValueSource(strings = {"spring", "jooq"})
    void preservesNullJoinedValuesAndRepeatedSelections(String engine) throws Exception {
        execute("INSERT INTO vente VALUES (43, NULL, 200)");
        DashboardQueryPlan joined = joinedPlan();
        ExecutedQuery joinedResult = executeQuery(engine, joined);
        assertEquals(2, joinedResult.rows().size());
        assertEquals(42, ((Number) joinedResult.rows().get(0).get(0)).intValue());
        assertEquals(1, ((Number) joinedResult.rows().get(0).get(1)).intValue());
        assertEquals(43, ((Number) joinedResult.rows().get(1).get(0)).intValue());
        assertNull(joinedResult.rows().get(1).get(1));

        DashboardQueryPlan repeated = basePlan();
        repeated.getSelections().add(selection("id", "vente.id"));
        repeated.getSelections().add(selection("id", "vente.id"));
        DashboardSelectionAliases.assign(repeated);
        ExecutedQuery repeatedResult = executeQuery(engine, repeated);
        assertNotEquals(repeatedResult.columnLabels().get(0), repeatedResult.columnLabels().get(1));
        assertEquals(42, ((Number) repeatedResult.rows().getFirst().get(0)).intValue());
        assertEquals(42, ((Number) repeatedResult.rows().getFirst().get(1)).intValue());
    }

    @ParameterizedTest
    @ValueSource(strings = {"spring", "jooq"})
    void executesSumAndAverageWithTargetedHavingAndSort(String engine) throws Exception {
        execute("INSERT INTO vente VALUES (43, NULL, 200)");
        DashboardQueryPlan plan = basePlan();
        DashboardQuerySelection sum = aggregate("montant", StatisticType.SUM);
        DashboardQuerySelection average = aggregate("montant", StatisticType.AVG);
        plan.getSelections().addAll(List.of(sum, average));
        DashboardSelectionAliases.assign(plan);

        DashboardFilter filter = new DashboardFilter("vente.montant", ">", 140, DashboardLogicalOperator.AND);
        filter.setSelectionAlias(average.getAlias());
        filter.setNormalizedType(DashboardFilterValueType.DECIMAL);
        plan.getOptions().getFilters().add(filter);
        DashboardSort sort = new DashboardSort("vente.montant", DashboardSortDirection.DESC);
        sort.setSelectionAlias(average.getAlias());
        plan.getOptions().getSorts().add(sort);

        ExecutedQuery result = executeQuery(engine, plan);
        String sql = result.sql();
        assertTrue(sql.toUpperCase().contains("AVG("), sql);
        assertFalse(sql.toUpperCase().contains("HAVING \"" + average.getAlias().toUpperCase() + "\""), sql);
        if (engine.equals("spring")) {
            assertTrue(sql.contains("HAVING AVG(\"vente\".\"montant\") > ?1"), sql);
        } else {
            assertTrue(sql.toLowerCase().contains("having (avg(\"vente\".\"montant\") > ?)"), sql);
        }
        assertEquals(1, result.rows().size());
        assertEquals(0, new java.math.BigDecimal("300").compareTo((java.math.BigDecimal) result.rows().getFirst().get(0)));
        assertEquals(0, new java.math.BigDecimal("150").compareTo((java.math.BigDecimal) result.rows().getFirst().get(1)));
    }

    private static DashboardQuerySelection aggregate(String key, StatisticType statistic) {
        DashboardQuerySelection selection = selection(key, "vente.montant");
        selection.setStatisticExpression(new DashboardStatisticExpression(statistic, "vente.montant", null, false));
        return selection;
    }

    private ExecutedQuery executeQuery(String engine, DashboardQueryPlan plan) throws Exception {
        if (engine.equals("spring")) {
            SpringMvcRenderedQuery rendered = SpringMvcDashboardQueryRenderer.render(plan);
            String jdbcSql = rendered.getSql().replaceAll("\\?\\d+", "?");
            System.out.println("spring selection aliases postgres: " + rendered.getSql());
            try (PreparedStatement statement = connection.prepareStatement(jdbcSql)) {
                for (int i = 0; i < rendered.getParameters().size(); i++) {
                    statement.setObject(i + 1, rendered.getParameters().get(i));
                }
                try (ResultSet rows = statement.executeQuery()) {
                    return readRows(rendered.getSql(), rows);
                }
            }
        }
        Select<?> query = new JooqDashboardQueryRenderer(connection, DSL.using(connection, SQLDialect.POSTGRES))
                .render(plan);
        System.out.println("jooq selection aliases postgres: " + query.getSQL());
        var result = DSL.using(connection, SQLDialect.POSTGRES).fetch(query);
        List<String> labels = java.util.Arrays.stream(result.fields()).map(org.jooq.Field::getName).toList();
        List<List<Object>> values = result.stream()
                .map(row -> java.util.stream.IntStream.range(0, row.size())
                        .mapToObj(row::get)
                        .toList())
                .toList();
        return new ExecutedQuery(query.getSQL(), labels, values);
    }

    private static ExecutedQuery readRows(String sql, ResultSet rows) throws SQLException {
        int columnCount = rows.getMetaData().getColumnCount();
        List<String> labels = new java.util.ArrayList<>(columnCount);
        for (int i = 1; i <= columnCount; i++) {
            labels.add(rows.getMetaData().getColumnLabel(i));
        }
        List<List<Object>> values = new java.util.ArrayList<>();
        while (rows.next()) {
            List<Object> row = new java.util.ArrayList<>(columnCount);
            for (int i = 1; i <= columnCount; i++) {
                row.add(rows.getObject(i));
            }
            values.add(row);
        }
        return new ExecutedQuery(sql, labels, values);
    }

    private record ExecutedQuery(String sql, List<String> columnLabels, List<List<Object>> rows) { }
}
