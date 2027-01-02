package dashboard;

import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.Select;
import org.jooq.impl.DSL;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.labs.genesis.config.Constantes;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.TableReference;
import org.labs.genesis.dashboard.model.*;
import org.labs.genesis.dashboard.query.*;
import org.labs.genesis.dashboard.technology.springmvc.query.SpringMvcRenderedQuery;
import org.labs.genesis.dashboard.technology.springmvc.query.SpringMvcDashboardQueryRenderer;
import org.labs.genesis.forms.renderer.provider.JooqDashboardQueryRenderer;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.labs.genesis.dashboard.model.DashboardEnums.*;

@EnabledIfEnvironmentVariable(named = "GENESIS_TEST_POSTGRES_URL", matches = ".+")
class PostgreSqlPhysicalNamesIntegrationTest {
    private Connection connection;
    private String schema;
    private String archiveSchema;

    @BeforeEach
    void createIsolatedFixture() throws Exception {
        String url = System.getenv("GENESIS_TEST_POSTGRES_URL");
        assertTrue(url.matches("jdbc:postgresql:.*/genesis_pr323_validation(?:\\?.*)?"),
                "The integration suite may only connect to genesis_pr323_validation");
        connection = DriverManager.getConnection(url, System.getenv("GENESIS_TEST_POSTGRES_USER"),
                System.getenv("GENESIS_TEST_POSTGRES_PASSWORD"));
        assertEquals("genesis_pr323_validation", connection.getCatalog());
        connection.setAutoCommit(false);
        String suffix = UUID.randomUUID().toString().replace("-", "");
        schema = "genesis_issue280_" + suffix;
        archiveSchema = schema + "_archive";
        execute("CREATE SCHEMA \"" + schema + "\"");
        execute("CREATE SCHEMA \"" + archiveSchema + "\"");
        execute("SET LOCAL search_path TO \"" + schema + "\"");
        execute("CREATE TABLE region_finale (id integer PRIMARY KEY, nom_region text NOT NULL)");
        execute("CREATE TABLE client_final (id integer PRIMARY KEY, region_id integer NOT NULL REFERENCES region_finale(id), \"nomComplet\" text)");
        execute("CREATE TABLE vente (id integer PRIMARY KEY, client_id integer NOT NULL REFERENCES client_final(id), montant numeric NOT NULL, active boolean NOT NULL)");
        execute("INSERT INTO region_finale VALUES (1, 'Nord')");
        execute("INSERT INTO client_final VALUES (10, 1, 'Alice'), (11, 1, 'Bob')");
        execute("INSERT INTO vente VALUES (100, 10, 100, true), (101, 11, 50, true)");
        execute("CREATE TABLE \"" + archiveSchema + "\".region_finale (id integer PRIMARY KEY, nom_region text NOT NULL)");
        execute("INSERT INTO \"" + archiveSchema + "\".region_finale VALUES (1, 'Wrong schema')");
        execute("CREATE TABLE \"MixedCase\" (\"MixedId\" integer PRIMARY KEY, \"MixedAmount\" numeric NOT NULL)");
        execute("INSERT INTO \"MixedCase\" VALUES (7, 42)");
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

    private TableReference reference(String table) {
        return new TableReference(connectionCatalog(), schema, table);
    }

    private String connectionCatalog() {
        try {
            return connection.getCatalog();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private DashboardQueryPlan regionalPlan(String aggregateSqlAlias) {
        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.setDatabaseId(Constantes.PostgreSQL_ID);
        plan.setSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        plan.setSourceReference(reference("vente"));

        DashboardQuerySelection region = new DashboardQuerySelection();
        region.setColumnName("region_finale.nom_region");
        region.setAlias("region");
        plan.getSelections().add(region);
        DashboardQuerySelection total = new DashboardQuerySelection();
        total.setColumnName("vente.montant");
        total.setAlias("total");
        total.setStatisticExpression(new DashboardStatisticExpression(StatisticType.SUM, "vente.montant", aggregateSqlAlias, false));
        plan.getSelections().add(total);
        plan.getGroupBy().add("region_finale.nom_region");

        DashboardJoin client = new DashboardJoin();
        client.setTable("client_final");
        client.setTableReference(reference("client_final"));
        client.setType(DashboardJoinType.LEFT);
        client.getConditions().add(new DashboardJoinCondition("vente", "client_id", "client_final", "id"));
        plan.getJoins().add(client);
        DashboardJoin regionJoin = new DashboardJoin();
        regionJoin.setTable("region_finale");
        regionJoin.setTableReference(reference("region_finale"));
        regionJoin.setType(DashboardJoinType.LEFT);
        regionJoin.getConditions().add(new DashboardJoinCondition("client_final", "region_id", "region_finale", "id"));
        plan.getJoins().add(regionJoin);

        plan.getOptions().getFilters().add(typedFilter(
                "vente.active", "is", true, DashboardLogicalOperator.AND, DashboardFilterValueType.BOOLEAN));
        plan.getOptions().getFilters().add(typedFilter(
                "region", "is", "Nord", DashboardLogicalOperator.AND, DashboardFilterValueType.TEXT));
        plan.getOptions().getFilters().add(typedFilter(
                "total", ">", 100, DashboardLogicalOperator.AND, DashboardFilterValueType.DECIMAL));
        plan.getOptions().getSorts().add(new DashboardSort("region", DashboardSortDirection.ASC));
        return plan;
    }

    private DashboardQueryPlan mixedCasePlan() {
        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.setDatabaseId(Constantes.PostgreSQL_ID);
        plan.setSource(new DashboardDataSource("MixedCase", DashboardSourceType.TABLE));
        plan.setSourceReference(reference("MixedCase"));
        DashboardQuerySelection selection = new DashboardQuerySelection();
        selection.setColumnName("\"MixedCase\".\"MixedAmount\"");
        selection.setAlias("amount");
        plan.getSelections().add(selection);
        plan.getOptions().getFilters().add(typedFilter(
                "\"MixedCase\".\"MixedId\"", "is", 7, DashboardLogicalOperator.AND, DashboardFilterValueType.INTEGER));
        plan.getOptions().getSorts().add(new DashboardSort("amount", DashboardSortDirection.DESC));
        return plan;
    }

    private static DashboardFilter typedFilter(
            String column,
            String operator,
            Object value,
            DashboardLogicalOperator relation,
            DashboardFilterValueType type
    ) {
        DashboardFilter filter = new DashboardFilter(column, operator, value, relation);
        filter.setNormalizedType(type);
        return filter;
    }

    private List<ResultRow> executeSpring(DashboardQueryPlan plan) throws Exception {
        SpringMvcRenderedQuery rendered = SpringMvcDashboardQueryRenderer.render(plan);
        System.out.println("spring postgres: " + rendered.getSql());
        String jdbcSql = rendered.getSql().replaceAll("\\?\\d+", "?");
        try (PreparedStatement statement = connection.prepareStatement(jdbcSql)) {
            for (int i = 0; i < rendered.getParameters().size(); i++) {
                statement.setObject(i + 1, rendered.getParameters().get(i));
            }
            try (ResultSet rows = statement.executeQuery()) {
                List<ResultRow> result = new ArrayList<>();
                while (rows.next()) {
                    result.add(new ResultRow(rows.getString(1), rows.getBigDecimal(2)));
                }
                return result;
            }
        }
    }

    private List<ResultRow> executeJooq(DashboardQueryPlan plan) throws Exception {
        DSLContext dsl = DSL.using(connection, SQLDialect.POSTGRES);
        Select<?> query = new JooqDashboardQueryRenderer(connection, dsl).render(plan);
        System.out.println("jooq postgres: " + query.getSQL());
        var rows = dsl.fetch(query);
        List<ResultRow> result = new ArrayList<>();
        for (var row : rows) {
            result.add(new ResultRow(row.get(0, String.class), row.get(1, BigDecimal.class)));
        }
        return result;
    }

    private record ResultRow(String region, BigDecimal total) { }

    @ParameterizedTest
    @ValueSource(strings = {"spring", "jooq"})
    void executesIndirectPhysicalNameAggregationFiltersSortAndSchemaIsolation(String engine) throws Exception {
        List<ResultRow> result = engine.equals("spring")
                ? executeSpring(regionalPlan("total"))
                : executeJooq(regionalPlan("total"));
        assertEquals(1, result.size());
        assertEquals("Nord", result.getFirst().region());
        assertEquals(0, new BigDecimal("150").compareTo(result.getFirst().total()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"spring", "jooq"})
    void executesIndirectPhysicalNameAggregationWithUnaliasedAggregateExpression(String engine) throws Exception {
        DashboardQueryPlan plan = regionalPlan(null);
        List<ResultRow> result = engine.equals("spring") ? executeSpring(plan) : executeJooq(plan);
        assertEquals(1, result.size());
        assertEquals("Nord", result.getFirst().region());
        assertEquals(0, new BigDecimal("150").compareTo(result.getFirst().total()));
    }

    @Test
    void executesDelimitedMixedCasePhysicalIdentifiersInBothRenderers() throws Exception {
        for (String engine : List.of("spring", "jooq")) {
            DashboardQueryPlan plan = mixedCasePlan();
            if (engine.equals("spring")) {
                var rendered = SpringMvcDashboardQueryRenderer.render(plan);
                System.out.println("spring postgres mixed case: " + rendered.getSql());
                String jdbcSql = rendered.getSql().replaceAll("\\?\\d+", "?");
                try (PreparedStatement statement = connection.prepareStatement(jdbcSql)) {
                    for (int i = 0; i < rendered.getParameters().size(); i++) {
                        statement.setObject(i + 1, rendered.getParameters().get(i));
                    }
                    try (ResultSet rows = statement.executeQuery()) {
                        assertTrue(rows.next());
                        assertEquals(0, new BigDecimal("42").compareTo(rows.getBigDecimal(1)));
                        assertFalse(rows.next());
                    }
                }
            } else {
                DSLContext dsl = DSL.using(connection, SQLDialect.POSTGRES);
                Select<?> query = new JooqDashboardQueryRenderer(connection, dsl).render(plan);
                System.out.println("jooq postgres mixed case: " + query.getSQL());
                assertFalse(query.getSQL().toUpperCase(Locale.ROOT).contains("CAST("));
                var rows = dsl.fetch(query);
                assertEquals(1, rows.size());
                assertEquals(0, new BigDecimal("42").compareTo(rows.getFirst().get(0, BigDecimal.class)));
            }
        }
    }
}
