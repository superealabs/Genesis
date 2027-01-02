package dashboard;

import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.labs.genesis.config.Constantes;
import org.labs.genesis.config.langage.FrameworkMVC;
import org.labs.genesis.config.langage.Language;
import org.labs.genesis.connexion.Credentials;
import org.labs.genesis.connexion.Database;
import org.labs.genesis.connexion.model.*;
import org.labs.genesis.dashboard.model.*;
import org.labs.genesis.dashboard.query.*;
import org.labs.genesis.dashboard.technology.springmvc.query.SpringMvcDashboardQueryRenderer;
import org.labs.genesis.dashboard.technology.springmvc.query.SpringMvcRenderedQuery;
import org.labs.genesis.forms.renderer.provider.JooqDashboardQueryRenderer;
import org.labs.utils.FileUtils;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.labs.genesis.dashboard.model.DashboardEnums.*;

/** Opt in with GENESIS_TEST_POSTGRES_URL, GENESIS_TEST_POSTGRES_USER and GENESIS_TEST_POSTGRES_PASSWORD.
 * Uses real JDBC and application configuration; all DDL/data are rolled back, including on failure.
 */
@Tag("postgresql")
@EnabledIfEnvironmentVariable(named = "GENESIS_TEST_POSTGRES_URL", matches = ".+")
class PostgreSqlCompositeJoinIntegrationTest {
    private Connection connection;
    private String schema;
    private Database database;
    private Language language;
    private FrameworkMVC framework;

    @BeforeEach
    void connectAndCreateIsolatedFixture() throws Exception {
        String url = System.getenv("GENESIS_TEST_POSTGRES_URL");
        assertTrue(url.matches("jdbc:postgresql:.*/genesis_pr323_validation(?:\\?.*)?"),
                "Composite join integration tests may only connect to genesis_pr323_validation");
        connection = DriverManager.getConnection(url,
                System.getenv("GENESIS_TEST_POSTGRES_USER"), System.getenv("GENESIS_TEST_POSTGRES_PASSWORD"));
        assertEquals("genesis_pr323_validation", connection.getCatalog());
        connection.setAutoCommit(false);
        schema = "genesis_issue1_" + UUID.randomUUID().toString().replace("-", "");
        execute("CREATE SCHEMA " + schema);
        execute("SET LOCAL search_path TO " + schema);
        execute("CREATE TABLE client (id integer, site integer, PRIMARY KEY (id, site))");
        execute("CREATE TABLE vente (client_id integer, site integer, montant numeric, "
                + "CONSTRAINT fk_vente_client FOREIGN KEY (client_id, site) REFERENCES client (id, site))");
        execute("INSERT INTO client VALUES (1,1), (1,2)");
        execute("INSERT INTO vente VALUES (1,1,100)");
        database = Arrays.stream(FileUtils.fromJson(Database[].class, Constantes.DATABASE_JSON))
                .filter(db -> db.getId() == Constantes.PostgreSQL_ID).findFirst().orElseThrow();
        Credentials credentials = new Credentials();
        credentials.setSchemaName(schema);
        database.setCredentials(credentials);
        database.setConstraintQueries();
        language = Arrays.stream(FileUtils.fromJson(Language[].class, Constantes.LANGUAGE_JSON))
                .filter(lang -> lang.getId() == Constantes.Java_ID).findFirst().orElseThrow();
        framework = Arrays.stream(FileUtils.fromYaml(FrameworkMVC[].class, Constantes.FRAMEWORK_MVC_YAML))
                .filter(fw -> fw.getId() == Constantes.Spring_MVC_ID).findFirst().orElseThrow();
    }

    @AfterEach
    void rollback() throws SQLException {
        if (connection != null) {
            try { connection.rollback(); } finally { connection.close(); }
        }
    }

    private void execute(String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) { statement.execute(sql); }
    }

    private TableMetadata load(String name) throws Exception {
        TableMetadata table = new TableMetadata();
        table.setTableName(name);
        table.initialize(connection, database.getCredentials(), database, language, framework);
        return table;
    }

    private DashboardQueryPlan plan(TableMetadata sale, TableMetadata client) {
        DashboardVisualization visualization = new DashboardVisualization();
        visualization.getFields().add(new DashboardField("client", "client.site", DashboardFieldRole.DIMENSION));
        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.setSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        plan.setSourceReference(DashboardPhysicalNames.reference(sale, List.of(sale, client)));
        plan.setDatabaseId(Constantes.PostgreSQL_ID);
        plan.getJoins().addAll(DashboardJoinResolver.resolve(visualization, sale, List.of(sale, client)));
        for (String name : List.of("vente.montant", "client.site")) {
            DashboardQuerySelection selection = new DashboardQuerySelection();
            selection.setColumnName(name);
            plan.getSelections().add(selection);
        }
        return plan;
    }

    private String render(String engine, DashboardQueryPlan plan) {
        String sql = engine.equals("spring") ? SpringMvcDashboardQueryRenderer.render(plan).getSql()
                : new JooqDashboardQueryRenderer(connection, DSL.using(connection, SQLDialect.POSTGRES)).render(plan).getSQL();
        assertFalse(sql.toUpperCase(Locale.ROOT).contains("DISTINCT"));
        System.out.println(engine + ": " + sql);
        return sql;
    }

    private void assertRowsAndSum(String engine, DashboardQueryPlan plan, int expectedRows, String expectedSum, int nullClients) throws SQLException {
        int rows = 0;
        int nulls = 0;
        try (Statement statement = connection.createStatement(); ResultSet rs = statement.executeQuery(render(engine, plan))) {
            while (rs.next()) {
                rows++;
                if (rs.getObject(2) == null) nulls++;
                else assertEquals(1, rs.getInt(2));
            }
        }
        assertEquals(expectedRows, rows, "No duplicate sales");
        assertEquals(nullClients, nulls, "LEFT JOIN must retain nullable references");
        DashboardQueryPlan aggregate = new DashboardQueryPlan();
        aggregate.setSource(plan.getSource());
        aggregate.getJoins().addAll(plan.getJoins());
        for (DashboardStatisticExpression statistic : List.of(
                new DashboardStatisticExpression(StatisticType.COUNT, null, "row_count", true),
                new DashboardStatisticExpression(StatisticType.SUM, "vente.montant", "total", false))) {
            DashboardQuerySelection selection = new DashboardQuerySelection();
            selection.setStatisticExpression(statistic);
            aggregate.getSelections().add(selection);
        }
        try (Statement statement = connection.createStatement(); ResultSet rs = statement.executeQuery(render(engine, aggregate))) {
            assertTrue(rs.next());
            assertEquals(expectedRows, rs.getLong(1));
            assertEquals(0, new BigDecimal(expectedSum).compareTo(rs.getBigDecimal(2)));
            assertFalse(rs.next());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"spring", "jooq"})
    void executesCompositeJoinWithoutDuplicatesAndPreservesNullableReferences(String engine) throws Exception {
        TableMetadata sale = load("vente");
        TableMetadata client = load("client");
        ColumnMetadata clientIdColumn = Arrays.stream(sale.getColumns())
                .filter(column -> "client_id".equals(column.getReferencedColumn()))
                .findFirst()
                .orElseThrow();
        String clientIdJavaType = clientIdColumn.getType();
        assertEquals(Types.INTEGER, clientIdColumn.getJdbcDataType());
        assertEquals("int4", clientIdColumn.getJdbcTypeName());
        assertEquals(1, sale.getForeignKeys().size());
        var key = sale.getForeignKeys().getFirst();
        assertEquals("fk_vente_client", key.name());
        // PostgreSQL JDBC may return NULL catalogs even when Connection.getCatalog() is non-null.
        // Preserve what the driver actually reports rather than inventing a catalog value.
        try (ResultSet imported = connection.getMetaData().getImportedKeys(connection.getCatalog(), schema, "vente")) {
            assertTrue(imported.next());
            assertEquals(new ForeignKeyMetadata.TableReference(imported.getString("FKTABLE_CAT"), schema, "vente"), key.foreignTable());
            assertEquals(new ForeignKeyMetadata.TableReference(imported.getString("PKTABLE_CAT"), schema, "client"), key.primaryTable());
        }
        assertEquals(List.of(new ForeignKeyMetadata.ColumnPair(1, "client_id", "id"),
                new ForeignKeyMetadata.ColumnPair(2, "site", "site")), key.columns());
        DashboardQueryPlan plan = plan(sale, client);
        assertEquals(clientIdJavaType, clientIdColumn.getType(),
                "Dashboard type resolution must not alter the Java CRUD type");
        assertEquals(1, plan.getJoins().size());
        assertEquals(2, plan.getJoins().getFirst().getConditions().size());
        assertRowsAndSum(engine, plan, 1, "100", 0);
        // MATCH SIMPLE permits either component to be NULL; each row must survive once.
        execute("INSERT INTO vente VALUES (NULL,NULL,7), (1,NULL,11), (NULL,1,13)");
        assertRowsAndSum(engine, plan, 4, "131", 3);
    }

    @Test
    void jdbcPathsMustNotConnectHomonymousTablesFromDifferentSchemas() throws Exception {
        TableMetadata sale = load("vente");
        TableMetadata localClient = load("client");
        String other = schema + "_archive";
        execute("CREATE SCHEMA " + other);
        execute("CREATE TABLE " + other + ".region (id integer PRIMARY KEY)");
        execute("CREATE TABLE " + other + ".client (id integer, site integer, region_id integer, "
                + "PRIMARY KEY(id,site), FOREIGN KEY(region_id) REFERENCES " + other + ".region(id))");
        database.getCredentials().setSchemaName(other);
        TableMetadata archiveClient;
        TableMetadata archiveRegion;
        try {
            archiveClient = load("client");
            archiveRegion = load("region");
        } finally {
            database.getCredentials().setSchemaName(schema);
        }
        assertEquals(schema, sale.getForeignKeys().getFirst().primaryTable().schema());
        assertEquals(other, archiveClient.getForeignKeys().getFirst().foreignTable().schema());
        DashboardVisualization visualization = new DashboardVisualization();
        visualization.getFields().add(new DashboardField("region", "region.id", DashboardFieldRole.DIMENSION));
        assertThrows(IllegalArgumentException.class, () -> DashboardJoinResolver.resolve(visualization, sale,
                List.of(sale, localClient, archiveClient, archiveRegion)),
                "The local client has no relationship to the archive region");
    }

    @Test
    void inverseCompositeJoinFromClientWithoutOutgoingKeysWithRealPostgresMetadata() throws Exception {
        TableMetadata sale = load("vente");
        TableMetadata client = load("client");
        assertTrue(client.getForeignKeys().isEmpty());
        assertEquals(2, sale.getForeignKeys().getFirst().columns().size());
        System.out.println("inverse client table=" + client.getTableReference()
                + "; referenced client=" + sale.getForeignKeys().getFirst().primaryTable());
        DashboardVisualization visualization = new DashboardVisualization();
        visualization.getFields().add(new DashboardField("sale", "vente.montant", DashboardFieldRole.MEASURE));
        var joins = DashboardJoinResolver.resolve(visualization, client, List.of(sale, client));
        assertEquals(1, joins.size());
        assertEquals("vente", joins.getFirst().getTable());
        assertEquals(DashboardJoinType.LEFT, joins.getFirst().getType());
        assertEquals(2, joins.getFirst().getConditions().size());
    }

    @ParameterizedTest
    @ValueSource(strings = {"spring", "jooq"})
    void rowFilterOnUnselectedJoinedTableUsesPhysicalWhereColumn(String engine) throws Exception {
        TableMetadata sale = load("vente");
        TableMetadata client = load("client");
        DashboardVisualization visualization = new DashboardVisualization();
        visualization.setType(DashboardVisualizationType.KPI);
        visualization.setDataSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        DashboardField total = new DashboardField("total", "vente.montant", DashboardFieldRole.MEASURE);
        total.setStatistic(StatisticType.SUM);
        visualization.getFields().add(total);

        DashboardFilter filter = new DashboardFilter("client.site", "=", "1", DashboardLogicalOperator.AND);
        filter.setScope(DashboardFilterScope.ROW);
        visualization.getQueryOptions().getFilters().add(filter);

        DashboardQueryPlan plan = DashboardQueryBuilder.build(visualization, sale, List.of(sale, client));
        DashboardFilter normalized = (DashboardFilter) plan.getOptions().getFilters().getFirst();
        assertEquals("client.site", normalized.getColumnName());
        assertNull(normalized.getSelectionAlias());
        assertNull(normalized.getSelectionSignature());
        assertEquals(List.of("client"), plan.getJoins().stream().map(DashboardJoin::getTable).toList());

        if ("spring".equals(engine)) {
            SpringMvcRenderedQuery query = SpringMvcDashboardQueryRenderer.render(plan);
            assertTrue(query.getSql().toLowerCase(Locale.ROOT).contains(" where "), query.getSql());
            assertFalse(query.getSql().toLowerCase(Locale.ROOT).contains(" having "), query.getSql());
            try (PreparedStatement statement = connection.prepareStatement(query.getSql().replaceAll("\\?\\d+", "?"))) {
                for (int i = 0; i < query.getParameters().size(); i++) {
                    statement.setObject(i + 1, query.getParameters().get(i));
                }
                try (ResultSet rows = statement.executeQuery()) {
                    assertTrue(rows.next());
                    assertEquals(0, new BigDecimal("100").compareTo(rows.getBigDecimal(1)));
                    assertFalse(rows.next());
                }
            }
        } else {
            var dsl = DSL.using(connection, SQLDialect.POSTGRES);
            var query = new JooqDashboardQueryRenderer(connection, dsl).render(plan);
            assertTrue(query.getSQL().toLowerCase(Locale.ROOT).contains(" where "), query.getSQL());
            assertFalse(query.getSQL().toLowerCase(Locale.ROOT).contains(" having "), query.getSQL());
            assertEquals(0, new BigDecimal("100").compareTo(dsl.fetch(query).getFirst().get(0, BigDecimal.class)));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"spring", "jooq"})
    void executesDirectJoinUsingNormalizedRealJdbcCatalog(String engine) throws Exception {
        TableMetadata sale = load("vente");
        TableMetadata client = load("client");
        var key = sale.getForeignKeys().getFirst();
        try (ResultSet imported = connection.getMetaData().getImportedKeys(connection.getCatalog(), schema, "vente")) {
            assertTrue(imported.next());
            var rawForeign = new ForeignKeyMetadata.TableReference(imported.getString("FKTABLE_CAT"), imported.getString("FKTABLE_SCHEM"), imported.getString("FKTABLE_NAME"));
            var rawPrimary = new ForeignKeyMetadata.TableReference(imported.getString("PKTABLE_CAT"), imported.getString("PKTABLE_SCHEM"), imported.getString("PKTABLE_NAME"));
            assertEquals(rawForeign, key.foreignTable());
            assertEquals(rawPrimary, key.primaryTable());
            System.out.println("raw foreign=" + rawForeign + "; raw primary=" + rawPrimary + "; normalized=" + key);
        }
        DashboardQueryPlan query = plan(sale, client);
        assertEquals(connection.getCatalog(), sale.getConnectionCatalog());
        assertEquals(connection.getCatalog(), query.getSourceReference().catalog());
        assertEquals(schema, query.getSourceReference().schema());
        assertEquals("vente", query.getSourceReference().name());
        assertEquals(1, query.getJoins().size());
        DashboardJoin join = query.getJoins().getFirst();
        assertEquals(connection.getCatalog(), join.getTableReference().catalog());
        assertEquals(schema, join.getTableReference().schema());
        assertEquals("client", join.getTableReference().name());
        assertEquals(DashboardJoinType.LEFT, join.getType());
        assertEquals(2, join.getConditions().size());
        assertEquals("vente", join.getConditions().get(0).getLeftTable());
        assertEquals("client_id", join.getConditions().get(0).getLeftColumn());
        assertEquals("client", join.getConditions().get(0).getRightTable());
        assertEquals("id", join.getConditions().get(0).getRightColumn());
        assertEquals("vente", join.getConditions().get(1).getLeftTable());
        assertEquals("site", join.getConditions().get(1).getLeftColumn());
        assertEquals("client", join.getConditions().get(1).getRightTable());
        assertEquals("site", join.getConditions().get(1).getRightColumn());
        assertRowsAndSum(engine, query, 1, "100", 0);
        execute("INSERT INTO vente VALUES (NULL,NULL,7), (1,NULL,11), (NULL,1,13)");
        assertRowsAndSum(engine, query, 4, "131", 3);
    }

    @ParameterizedTest
    @ValueSource(strings = {"spring", "jooq"})
    void executesInverseJoinFromClientWithoutOutgoingKeys(String engine) throws Exception {
        TableMetadata sale = load("vente");
        TableMetadata client = load("client");
        assertTrue(client.getForeignKeys().isEmpty());
        DashboardVisualization visualization = new DashboardVisualization();
        visualization.getFields().add(new DashboardField("sale", "vente.montant", DashboardFieldRole.MEASURE));
        DashboardQueryPlan query = new DashboardQueryPlan();
        query.setSource(new DashboardDataSource("client", DashboardSourceType.TABLE));
        query.getJoins().addAll(DashboardJoinResolver.resolve(visualization, client, List.of(sale, client)));
        assertEquals(1, query.getJoins().size());
        assertEquals(2, query.getJoins().getFirst().getConditions().size());
        for (String name : List.of("client.site", "vente.montant")) {
            DashboardQuerySelection selection = new DashboardQuerySelection();
            selection.setColumnName(name);
            query.getSelections().add(selection);
        }
        int rows = 0, matched = 0, unmatched = 0;
        try (Statement statement = connection.createStatement(); ResultSet rs = statement.executeQuery(render(engine, query))) {
            while (rs.next()) {
                rows++;
                BigDecimal amount = rs.getBigDecimal(2);
                if (amount == null) { unmatched++; assertEquals(2, rs.getInt(1)); }
                else { matched++; assertEquals(1, rs.getInt(1)); assertEquals(0, new BigDecimal("100").compareTo(amount)); }
            }
        }
        assertEquals(2, rows);
        assertEquals(1, matched);
        assertEquals(1, unmatched);
    }

    @Test
    void preservesRawJdbcCatalogAndConnectionCatalogAcrossJsonAndResolution() throws Exception {
        TableMetadata sale = load("vente");
        TableMetadata client = load("client");
        var key = sale.getForeignKeys().getFirst();
        try (ResultSet imported = connection.getMetaData().getImportedKeys(connection.getCatalog(), schema, "vente")) {
            assertTrue(imported.next());
            assertEquals(imported.getString("FK_NAME"), key.name());
            assertEquals(imported.getString("FKTABLE_CAT"), key.foreignTable().catalog());
            assertEquals(imported.getString("PKTABLE_CAT"), key.primaryTable().catalog());
        }
        assertEquals(connection.getCatalog(), sale.getConnectionCatalog());
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        var model = new org.labs.genesis.config.langage.generator.sync.models.TableGenerationModel(sale);
        TableMetadata restored = mapper.readValue(mapper.writeValueAsString(model),
                org.labs.genesis.config.langage.generator.sync.models.TableGenerationModel.class).generateTableMetadata();
        assertEquals(sale.getConnectionCatalog(), restored.getConnectionCatalog());
        assertEquals(sale.getTableReference(), restored.getTableReference());
        assertEquals(sale.getForeignKeys(), restored.getForeignKeys());
        assertEquals(1, plan(restored, client).getJoins().size());
        assertEquals(key, restored.getForeignKeys().getFirst());
    }

    @Test
    void jdbcPreservesCrossSchemaTargetAndResolverRejectsLocalNamesake() throws Exception {
        String other = schema + "_other";
        execute("CREATE SCHEMA " + other);
        execute("CREATE TABLE " + other + ".client (id integer, site integer, PRIMARY KEY (id,site))");
        execute("CREATE TABLE cross_sale (client_id integer, site integer, "
                + "FOREIGN KEY (client_id,site) REFERENCES " + other + ".client(id,site))");
        TableMetadata sale = load("cross_sale");
        assertEquals(other, sale.getForeignKeys().getFirst().primaryTable().schema());
        TableMetadata localClient = load("client");
        DashboardVisualization visualization = new DashboardVisualization();
        visualization.getFields().add(new DashboardField("site", "client.site", DashboardFieldRole.DIMENSION));
        assertThrows(IllegalArgumentException.class,
                () -> DashboardJoinResolver.resolve(visualization, sale, List.of(sale, localClient)));
    }
}
