package dashboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.labs.genesis.config.langage.generator.sync.models.TableGenerationModel;
import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.connexion.model.ForeignKeyMetadata;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.ColumnPair;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.TableReference;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.dashboard.model.DashboardField;
import org.labs.genesis.dashboard.model.DashboardVisualization;
import org.labs.genesis.dashboard.query.DashboardJoin;
import org.labs.genesis.dashboard.query.DashboardJoinResolver;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.labs.genesis.dashboard.model.DashboardEnums.*;

class DashboardTableIdentityTest {
    private static TableReference ref(String catalog, String schema, String name) {
        return new TableReference(catalog, schema, name);
    }
    private static ForeignKeyMetadata key(String name, TableReference from, TableReference to) {
        return new ForeignKeyMetadata(name, from, to, List.of(
                new ColumnPair(1, "client_id", "id"), new ColumnPair(2, "client_site", "site")));
    }
    private static TableMetadata table(TableReference reference, ForeignKeyMetadata... keys) {
        TableMetadata result = new TableMetadata();
        result.setTableName(reference.name());
        result.setTableReference(reference);
        result.setColumns(new ColumnMetadata[0]);
        result.setForeignKeys(List.of(keys));
        result.setHasFk(keys.length > 0);
        return result;
    }
    private static List<DashboardJoin> resolve(TableMetadata source, String target, TableMetadata... tables) {
        DashboardVisualization chart = new DashboardVisualization();
        chart.getFields().add(new DashboardField("field", target + ".id", DashboardFieldRole.DIMENSION));
        return DashboardJoinResolver.resolve(chart, source, List.of(tables));
    }

    @ParameterizedTest
    @CsvSource({"db,public,db,archive", "db1,public,db2,public"})
    void homonymousIntermediateTablesInDifferentNamespacesCannotCreateAPath(
            String catalogA, String schemaA, String catalogB, String schemaB) {
        var sale = ref(catalogA, schemaA, "vente");
        var localClient = ref(catalogA, schemaA, "client");
        var remoteClient = ref(catalogB, schemaB, "client");
        var remoteRegion = ref(catalogB, schemaB, "region");
        var saleTable = table(sale, key("fk_sale", sale, localClient));
        var otherClientTable = table(remoteClient, key("fk_region", remoteClient, remoteRegion));
        assertThrows(IllegalArgumentException.class, () -> resolve(saleTable, "region", saleTable,
                table(localClient), otherClientTable, table(remoteRegion)));
    }

    @Test
    void validMultiLevelPathRemainsInSourceNamespaceDespiteHomonyms() {
        var sale = ref("db", "public", "vente");
        var client = ref("db", "public", "client");
        var region = ref("db", "public", "region");
        var foreignClient = ref("other", "archive", "client");
        var foreignRegion = ref("other", "archive", "region");
        var sales = table(sale, key("a", sale, client));
        var clients = table(client, key("b", client, region));
        var archive = table(foreignClient, key("c", foreignClient, foreignRegion));
        var joins = resolve(sales, "region", sales, clients, table(region), archive, table(foreignRegion));
        assertEquals(List.of("client", "region"), joins.stream().map(DashboardJoin::getTable).toList());
        assertTrue(joins.stream().allMatch(j -> j.getType() == DashboardJoinType.LEFT && j.getConditions().size() == 2));
    }

    @Test
    void inverseJoinWorksForExplicitlyIdentifiedSourceWithNoOutgoingKeys() {
        var sale = ref("db", "sales", "vente");
        var client = ref("db", "sales", "client");
        var saleTable = table(sale, key("fk_client", sale, client));
        var clientTable = table(client);
        var joins = resolve(clientTable, "vente", saleTable, clientTable);
        assertEquals(1, joins.size());
        assertEquals("vente", joins.getFirst().getTable());
        assertEquals(2, joins.getFirst().getConditions().size());
    }

    @Test
    void ambiguousLegacySourceWithTwoIncomingHomonymsIsRejected() {
        var clientA = ref("db", "a", "client");
        var clientB = ref("db", "b", "client");
        var saleA = ref("db", "a", "vente");
        var saleB = ref("db", "b", "vente");
        var source = table(clientA);
        source.setTableReference(null);
        var a = table(saleA, key("a", saleA, clientA));
        var b = table(saleB, key("b", saleB, clientB));
        var error = assertThrows(IllegalArgumentException.class, () -> resolve(source, "vente", source, a, b));
        assertTrue(error.getMessage().toLowerCase().contains("ambiguous"));
    }

    @Test
    void targetOnlyInAnotherSchemaIsRejected() {
        var sale = ref("db", "a", "vente");
        var client = ref("db", "a", "client");
        var region = ref("db", "b", "region");
        var other = ref("db", "b", "store");
        var source = table(sale, key("a", sale, client));
        var remote = table(other, key("b", other, region));
        assertThrows(IllegalArgumentException.class, () -> resolve(source, "region", source, table(client), remote, table(region)));
    }

    @ParameterizedTest
    @CsvSource(value = {"issue_1|public", "issue_1|<null>", "<null>|APP", "issue_1|dbo", "<null>|<null>"}, delimiter = '|', nullValues = "<null>")
    void preservesTableReferenceInConversionAndJsonIncludingNulls(String catalog, String schema) throws Exception {
        var expected = ref(catalog, schema, "client");
        var model = new TableGenerationModel(table(expected));
        assertEquals(expected, model.getTableReference());
        var mapper = new ObjectMapper();
        var restored = mapper.readValue(mapper.writeValueAsString(model), TableGenerationModel.class);
        assertEquals(expected, restored.getTableReference());
        assertEquals(expected, restored.generateTableMetadata().getTableReference());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(value = {"PostgreSQL|<null>|public", "MySQL|testdb|<null>", "Oracle|<null>|APP", "SQLServer|testdb|dbo", "all-null|<null>|<null>"}, delimiter = '|', nullValues = "<null>")
    void matchingDriverStyleNullNamespacesPermitBothDirections(String label, String catalog, String schema) {
        var sale = ref(catalog, schema, "vente");
        var client = ref(catalog, schema, "client");
        var sales = table(sale, key("fk_client", sale, client));
        var clients = table(client);
        assertEquals(1, resolve(sales, "client", sales, clients).size());
        assertEquals(1, resolve(clients, "vente", sales, clients).size());
    }

    @Test
    void inverseJoinWithPostgresNullJdbcCatalogAndNonNullConnectionCatalog() {
        // Typical PostgreSQL JDBC response: a table with imported keys is identified by
        // FKTABLE_CAT=NULL, but a table without them keeps Connection.getCatalog().
        var sale = ref(null, "public", "vente");
        var jdbcClient = ref(null, "public", "client");
        var connectionClient = ref("issue_1", "public", "client");
        var sales = table(sale, key("fk_client", sale, jdbcClient));
        var clients = table(connectionClient);
        assertEquals(1, resolve(clients, "vente", sales, clients).size());
    }
}
