package dashboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.labs.genesis.config.langage.generator.sync.models.TableGenerationModel;
import org.labs.genesis.connexion.model.*;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.*;
import org.labs.genesis.dashboard.model.*;
import org.labs.genesis.dashboard.query.*;
import org.labs.genesis.dashboard.technology.springmvc.query.SpringMvcDashboardQueryRenderer;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.labs.genesis.dashboard.model.DashboardEnums.*;

class DashboardCompositeJoinTest {
    private ForeignKeyMetadata key(String name, String from, String to, String prefix) {
        return new ForeignKeyMetadata(name, new TableReference("issue_1", "public", from),
                new TableReference("issue_1", "public", to), List.of(
                new ColumnPair(1, prefix + "_id", "client_id"),
                new ColumnPair(2, prefix + "_site", "site_id")));
    }

    private TableMetadata table(String name, ForeignKeyMetadata... keys) {
        TableMetadata table = new TableMetadata();
        table.setTableName(name);
        TableReference reference = Arrays.stream(keys)
                .map(ForeignKeyMetadata::foreignTable)
                .filter(candidate -> candidate.name().equals(name))
                .findFirst()
                .orElseGet(() -> Arrays.stream(keys)
                        .map(ForeignKeyMetadata::primaryTable)
                        .filter(candidate -> candidate.name().equals(name))
                        .findFirst()
                        .orElse(new TableReference("issue_1", "public", name)));
        table.setTableReference(reference);
        table.setColumns(columns(name, keys));
        table.setForeignKeys(List.of(keys));
        table.setHasFk(keys.length > 0);
        return table;
    }

    private ColumnMetadata[] columns(String tableName, ForeignKeyMetadata... keys) {
        Set<String> names = new LinkedHashSet<>(List.of(
                "id", "client_id", "client_site", "site_id", "site", "tenant_id", "region_id", "montant"
        ));
        for (ForeignKeyMetadata key : keys) {
            if (key.foreignTable().name().equals(tableName)) {
                key.columns().forEach(column -> names.add(column.foreignColumn()));
            }
            if (key.primaryTable().name().equals(tableName)) {
                key.columns().forEach(column -> names.add(column.primaryColumn()));
            }
        }
        return names.stream().map(name -> {
            ColumnMetadata column = new ColumnMetadata();
            column.setName(name);
            column.setReferencedColumn(name);
            return column;
        }).toArray(ColumnMetadata[]::new);
    }

    private List<DashboardJoin> resolve(TableMetadata source, String target, TableMetadata... tables) {
        DashboardVisualization visualization = new DashboardVisualization();
        visualization.getFields().add(new DashboardField("dimension", target + ".client_id", DashboardFieldRole.DIMENSION));
        return DashboardJoinResolver.resolve(visualization, source, List.of(tables));
    }

    private void assertComposite(DashboardJoin join, String from, String to, String prefix) {
        assertEquals(DashboardJoinType.LEFT, join.getType());
        assertEquals(2, join.getConditions().size());
        for (int i = 0; i < 2; i++) {
            DashboardJoinCondition condition = join.getConditions().get(i);
            assertEquals(from, condition.getLeftTable());
            assertEquals(to, condition.getRightTable());
            assertEquals(prefix + (i == 0 ? "_id" : "_site"), condition.getLeftColumn());
            assertEquals(i == 0 ? "client_id" : "site_id", condition.getRightColumn());
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void resolvesOneCompositeLeftJoinWithPhysicalNamesInEitherDirection(boolean reverse) {
        TableMetadata sale = table("vente", key("fk_client", "vente", "client", "client"));
        TableMetadata client = table("client");
        var joins = resolve(reverse ? client : sale, reverse ? "vente" : "client", sale, client);
        assertEquals(1, joins.size());
        assertEquals(reverse ? "vente" : "client", joins.getFirst().getTable());
        assertComposite(joins.getFirst(), "vente", "client", "client");
    }

    @Test
    void doesNotMergeTwoConstraintsToTheSameTable() {
        // Existing BFS chooses one path; it must never combine billing and shipping predicates.
        TableMetadata sale = table("vente", key("b_shipping", "vente", "client", "shipping"),
                key("a_billing", "vente", "client", "billing"));
        var joins = resolve(sale, "client", sale, table("client"));
        assertEquals(1, joins.size());
        assertComposite(joins.getFirst(), "vente", "client", "billing");
    }

    @Test
    void preservesMultiLevelTraversal() {
        TableMetadata sale = table("vente", key("fk_client", "vente", "client", "client"));
        TableMetadata client = table("client", key("fk_region", "client", "region", "region"));
        var joins = resolve(sale, "region", sale, client, table("region"));
        assertEquals(List.of("client", "region"), joins.stream().map(DashboardJoin::getTable).toList());
        assertComposite(joins.get(0), "vente", "client", "client");
        assertComposite(joins.get(1), "client", "region", "region");
    }

    @ParameterizedTest
    @ValueSource(strings = {"schema", "catalog"})
    void rejectsCrossNamespaceForeignKeyInsteadOfJoiningLocalNamesake(String namespace) {
        ForeignKeyMetadata original = key("fk_client", "vente", "client", "client");
        ForeignKeyMetadata cross = new ForeignKeyMetadata(original.name(), original.foreignTable(),
                new TableReference(namespace.equals("catalog") ? "other_db" : "issue_1",
                        namespace.equals("schema") ? "other_schema" : "public", "client"), original.columns());
        TableMetadata sale = table("vente", cross);
        var error = assertThrows(IllegalArgumentException.class, () -> resolve(sale, "client", sale, table("client")));
        assertTrue(error.getMessage().contains("No relationship path"));
    }

    @Test
    void doesNotConnectPathsThroughHomonymousTablesInDifferentSchemas() {
        TableMetadata sale = table("vente", key("fk_client", "vente", "client", "client"));
        ForeignKeyMetadata archiveKey = new ForeignKeyMetadata("fk_region",
                new TableReference("issue_1", "archive", "client"),
                new TableReference("issue_1", "archive", "region"),
                List.of(new ColumnPair(1, "region_id", "id")));
        TableMetadata archiveClient = table("client", archiveKey);
        // public.client and archive.client are different graph vertices.
        // Neither individual constraint crosses schemas, but chaining them is invalid.
        assertThrows(IllegalArgumentException.class,
                () -> resolve(sale, "region", sale, table("client"), archiveClient, table("region")));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void legacyForeignKeysRequireMetadataRefresh(boolean hasFlag) {
        TableMetadata sale = table("vente");
        sale.setForeignKeys(null);
        sale.setHasFk(hasFlag);
        if (!hasFlag) {
            ColumnMetadata oldColumn = new ColumnMetadata();
            oldColumn.setForeign(true);
            oldColumn.setReferencedColumn("client_id");
            sale.setColumns(new ColumnMetadata[]{oldColumn});
        }
        var error = assertThrows(IllegalStateException.class, () -> resolve(sale, "client", sale, table("client")));
        assertTrue(error.getMessage().contains("Refresh database metadata"));
    }

    @Test
    void legacyTableWithoutForeignKeysCanBeTarget() {
        TableMetadata sale = table("vente", key("fk_client", "vente", "client", "client"));
        TableMetadata client = table("client");
        client.setForeignKeys(null);
        assertEquals(1, resolve(sale, "client", sale, client).size());
    }

    @Test
    void conversionAndJsonRoundTripPreserveConstraintsAndResolution() throws Exception {
        TableMetadata original = table("vente", key("fk_client", "vente", "client", "client"),
                new ForeignKeyMetadata(null, new TableReference("issue_1", "public", "vente"),
                        new TableReference("other_db", "archive", "client"), List.of(new ColumnPair(1, "old_id", "id"))));
        TableGenerationModel model = new TableGenerationModel(original);
        assertEquals(original.getForeignKeys(), model.getForeignKeys());
        assertEquals(original.getForeignKeys(), model.generateTableMetadata().getForeignKeys());
        ObjectMapper mapper = new ObjectMapper();
        TableMetadata restored = mapper.readValue(mapper.writeValueAsString(model), TableGenerationModel.class).generateTableMetadata();
        assertEquals(original.getForeignKeys(), restored.getForeignKeys());
        assertComposite(resolve(restored, "client", restored, table("client")).getFirst(), "vente", "client", "client");
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3})
    void springRendererAndsEveryCompositeCondition(int size) {
        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.setSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        DashboardQuerySelection selection = new DashboardQuerySelection();
        selection.setColumnName("vente.montant");
        plan.getSelections().add(selection);
        DashboardJoin join = new DashboardJoin();
        join.setTable("client");
        join.setType(DashboardJoinType.LEFT);
        join.getConditions().add(new DashboardJoinCondition("vente", "client_id", "client", "id"));
        join.getConditions().add(new DashboardJoinCondition("vente", "site", "client", "site"));
        if (size == 3) join.getConditions().add(new DashboardJoinCondition("vente", "tenant_id", "client", "tenant_id"));
        plan.getJoins().add(join);
        assertEquals("SELECT \"vente\".\"montant\" FROM \"vente\" LEFT JOIN \"client\" ON \"vente\".\"client_id\" = \"client\".\"id\" AND \"vente\".\"site\" = \"client\".\"site\""
                + (size == 3 ? " AND \"vente\".\"tenant_id\" = \"client\".\"tenant_id\"" : ""), SpringMvcDashboardQueryRenderer.render(plan).getSql());
    }
}
