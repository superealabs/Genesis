package dashboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.connexion.model.ForeignKeyMetadata;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.ColumnPair;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.TableReference;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.dashboard.model.*;
import org.labs.genesis.dashboard.query.*;
import org.labs.genesis.dashboard.rules.DashboardMetadataValidator;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.labs.genesis.dashboard.model.DashboardEnums.*;

class DashboardSelectionResolverTest {
    private static DashboardQueryPlan planWithSameColumnAggregates() {
        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.setSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        plan.getSelections().add(selection("sumTotal", "sum_total", StatisticType.SUM, "vente.montant"));
        plan.getSelections().add(selection("avgTotal", "avg_total", StatisticType.AVG, "vente.montant"));
        plan.getSelections().add(selection("region", "region", null, "vente.region_id"));
        return plan;
    }

    private static DashboardQuerySelection selection(String key, String alias, StatisticType statistic, String column) {
        DashboardQuerySelection selection = new DashboardQuerySelection();
        selection.setKey(key);
        selection.setAlias(alias);
        selection.setColumnName(column);
        if (statistic != null) {
            selection.setStatisticExpression(new DashboardStatisticExpression(statistic, column, alias, false));
        }
        return selection;
    }

    @Test
    void explicitAliasesResolveSameColumnAggregatesIndependently() {
        DashboardQueryPlan plan = planWithSameColumnAggregates();

        assertEquals(StatisticType.SUM,
                DashboardSelectionResolver.resolve(plan, "vente.montant", "sum_total").getStatisticExpression().getStatistic());
        assertEquals(StatisticType.AVG,
                DashboardSelectionResolver.resolve(plan, "vente.montant", "avg_total").getStatisticExpression().getStatistic());
    }

    @Test
    void rejectsUnknownOrInconsistentSelectionAliases() {
        DashboardQueryPlan plan = planWithSameColumnAggregates();

        assertThrows(IllegalArgumentException.class,
                () -> DashboardSelectionResolver.resolve(plan, "vente.region_id", "sum_total"));
        assertThrows(IllegalArgumentException.class,
                () -> DashboardSelectionResolver.resolve(plan, "vente.montant", "missing"));
        assertThrows(IllegalArgumentException.class,
                () -> DashboardSelectionResolver.resolve(
                        plan,
                        "vente.montant",
                        "sum_total",
                        DashboardSelectionResolver.signature(plan.getSelections().get(1))
                ));
    }

    @Test
    void legacyPhysicalReferenceMustBeUnambiguousButNonSelectedColumnsRemainUnresolved() {
        DashboardQueryPlan plan = planWithSameColumnAggregates();

        assertThrows(IllegalArgumentException.class,
                () -> DashboardSelectionResolver.resolve(plan, "vente.montant", null));
        assertSame(plan.getSelections().get(0),
                DashboardSelectionResolver.resolve(plan, "sumTotal", null));
        assertNull(DashboardSelectionResolver.resolve(plan, "vente.client_id", null));
    }

    @Test
    void quotedPhysicalReferencesRetainCaseSensitiveIdentity() {
        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.getSelections().add(selection("upper", "upper_value", null, "\"Mixed\".\"Value\""));
        plan.getSelections().add(selection("lower", "lower_value", null, "\"Mixed\".\"value\""));

        assertSame(plan.getSelections().get(0),
                DashboardSelectionResolver.resolve(plan, "\"Mixed\".\"Value\"", "upper_value"));
        assertThrows(IllegalArgumentException.class,
                () -> DashboardSelectionResolver.resolve(plan, "\"Mixed\".\"value\"", "upper_value"));
    }

    @Test
    void validatorRejectsUnknownAliasAndAliasColumnMismatch() {
        TableMetadata source = new TableMetadata();
        source.setTableName("vente");
        ColumnMetadata amount = new ColumnMetadata();
        amount.setName("montant");
        amount.setReferencedColumn("montant");
        amount.setType("BigDecimal");
        amount.setColumnType("numeric");
        amount.setNumeric(true);
        source.setColumns(new ColumnMetadata[]{amount});

        DashboardVisualization visualization = new DashboardVisualization();
        visualization.setType(DashboardVisualizationType.KPI);
        visualization.setDataSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        DashboardField total = new DashboardField("total", "vente.montant", DashboardFieldRole.MEASURE);
        total.setStatistic(StatisticType.SUM);
        DashboardField average = new DashboardField("average", "vente.montant", DashboardFieldRole.MEASURE);
        average.setStatistic(StatisticType.AVG);
        visualization.getFields().addAll(List.of(total, average));
        DashboardFilter filter = new DashboardFilter("vente.montant", ">", 1, DashboardLogicalOperator.AND);
        filter.setSelectionAlias("total");
        visualization.getQueryOptions().getFilters().add(filter);

        assertTrue(DashboardMetadataValidator.isValid(visualization, source));
        filter.setColumnName("vente.other_amount");
        assertFalse(DashboardMetadataValidator.isValid(visualization, source));
        filter.setColumnName("vente.montant");
        filter.setSelectionAlias("unknown");
        assertFalse(DashboardMetadataValidator.isValid(visualization, source));
        filter.setSelectionAlias(null);
        filter.setColumnName("montant");
        assertFalse(DashboardMetadataValidator.isValid(visualization, source));
        filter.setColumnName("sel_montant");
        assertFalse(DashboardMetadataValidator.isValid(visualization, source),
                "A technical selection alias is not a physical column name");
    }

    private static TableMetadata table(String name, String schema, String tableName) {
        TableMetadata table = new TableMetadata();
        table.setTableName(name);
        table.setTableReference(new TableReference("db", schema, tableName));
        return table;
    }

    private static ColumnMetadata column(String property, String physical) {
        ColumnMetadata column = new ColumnMetadata();
        column.setName(property);
        column.setReferencedColumn(physical);
        column.setType("Integer");
        column.setColumnType("integer");
        column.setNumeric(true);
        return column;
    }

    @Test
    void builderPreservesExplicitSelectionAliasesInSortsAndNestedFilterCopies() {
        TableMetadata source = new TableMetadata();
        source.setTableName("vente");
        ColumnMetadata amount = new ColumnMetadata();
        amount.setName("montant");
        amount.setReferencedColumn("montant");
        amount.setType("BigDecimal");
        amount.setColumnType("numeric");
        amount.setNumeric(true);
        source.setColumns(new ColumnMetadata[]{amount});

        DashboardVisualization visualization = new DashboardVisualization();
        visualization.setType(DashboardVisualizationType.KPI);
        visualization.setDataSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        DashboardField sum = new DashboardField("sumTotal", "vente.montant", DashboardFieldRole.MEASURE);
        sum.setStatistic(StatisticType.SUM);
        DashboardField average = new DashboardField("avgTotal", "vente.montant", DashboardFieldRole.MEASURE);
        average.setStatistic(StatisticType.AVG);
        visualization.getFields().addAll(List.of(sum, average));

        DashboardSort sort = new DashboardSort("vente.montant", DashboardSortDirection.DESC);
        sort.setSelectionAlias("avgTotal");
        visualization.getQueryOptions().getSorts().add(sort);
        DashboardFilterGroup originalGroup = new DashboardFilterGroup();
        originalGroup.setOperator(DashboardLogicalOperator.OR);
        originalGroup.setRelationToPrevious(DashboardLogicalOperator.OR);
        DashboardFilter sumFilter = new DashboardFilter("vente.montant", ">", 10, DashboardLogicalOperator.AND);
        sumFilter.setSelectionAlias("sumTotal");
        DashboardFilter avgFilter = new DashboardFilter("vente.montant", "<", 20, DashboardLogicalOperator.OR);
        avgFilter.setSelectionAlias("avgTotal");
        originalGroup.addChild(sumFilter);
        originalGroup.addChild(avgFilter);
        visualization.getQueryOptions().getFilters().add(originalGroup);

        DashboardQueryPlan built = DashboardQueryBuilder.build(visualization, source, List.of(source));

        assertEquals("avgTotal", built.getOptions().getSorts().getFirst().getSelectionAlias());
        assertEquals("vente.montant", built.getOptions().getSorts().getFirst().getColumnName());
        assertEquals(
                DashboardSelectionResolver.signature(built.getSelections().get(1)),
                built.getOptions().getSorts().getFirst().getSelectionSignature()
        );
        DashboardFilterGroup copiedGroup = (DashboardFilterGroup) built.getOptions().getFilters().getFirst();
        assertNotSame(originalGroup, copiedGroup);
        assertEquals(DashboardLogicalOperator.OR, copiedGroup.getOperator());
        assertEquals(DashboardLogicalOperator.OR, copiedGroup.getRelationToPrevious());
        assertEquals("sumTotal", ((DashboardFilter) copiedGroup.getChildren().get(0)).getSelectionAlias());
        assertEquals("avgTotal", ((DashboardFilter) copiedGroup.getChildren().get(1)).getSelectionAlias());
        assertEquals(
                DashboardSelectionResolver.signature(built.getSelections().get(0)),
                ((DashboardFilter) copiedGroup.getChildren().get(0)).getSelectionSignature()
        );
        assertEquals("avgTotal", sort.getSelectionAlias(), "Building the plan must not mutate the source sort");
        assertEquals("sumTotal", sumFilter.getSelectionAlias());
        assertEquals("avgTotal", avgFilter.getSelectionAlias());
    }

    @Test
    void selectionAliasesSurviveConfigurationJsonRoundTrips() throws Exception {
        DashboardVisualization visualization = new DashboardVisualization();
        visualization.setType(DashboardVisualizationType.KPI);
        visualization.setDataSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        visualization.getFields().add(new DashboardField("sumTotal", "vente.montant", DashboardFieldRole.MEASURE));
        DashboardSort sort = new DashboardSort("vente.montant", DashboardSortDirection.DESC);
        sort.setSelectionAlias("sumTotal");
        sort.setSelectionSignature("sumTotal|SUM|vente.montant");
        visualization.getQueryOptions().getSorts().add(sort);
        DashboardFilter filter = new DashboardFilter("vente.montant", ">", 100, DashboardLogicalOperator.AND);
        filter.setSelectionAlias("sumTotal");
        filter.setSelectionSignature("sumTotal|SUM|vente.montant");

        ObjectMapper mapper = new ObjectMapper();
        DashboardVisualization restored = mapper.readValue(
                mapper.writeValueAsString(visualization), DashboardVisualization.class);
        DashboardFilter restoredFilter = mapper.readValue(mapper.writeValueAsString(filter), DashboardFilter.class);

        assertEquals("sumTotal", restored.getQueryOptions().getSorts().getFirst().getSelectionAlias());
        assertEquals("sumTotal|SUM|vente.montant",
                restored.getQueryOptions().getSorts().getFirst().getSelectionSignature());
        assertEquals("sumTotal", restoredFilter.getSelectionAlias());
        assertEquals("sumTotal|SUM|vente.montant", restoredFilter.getSelectionSignature());
    }

    @Test
    void technicalAliasesAreNotTreatedAsPhysicalJdbcNamesOrJoinTargets() {
        TableMetadata sale = table("vente", "sales", "vente");
        sale.setColumns(new ColumnMetadata[]{column("clientId", "client_id")});
        TableMetadata client = table("client", "sales", "client");
        client.setColumns(new ColumnMetadata[]{column("id", "id")});
        sale.setForeignKeys(List.of(new ForeignKeyMetadata(
                "fk_vente_client", sale.getTableReference(), client.getTableReference(),
                List.of(new ColumnPair(1, "client_id", "id")))));

        assertThrows(IllegalArgumentException.class,
                () -> DashboardPhysicalNames.findColumn("sel_client_id", sale, List.of(sale, client)));

        DashboardVisualization visualization = new DashboardVisualization();
        visualization.setDataSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        DashboardSort sort = new DashboardSort("client.id", DashboardSortDirection.ASC);
        sort.setSelectionAlias("sel_client_id");
        visualization.getQueryOptions().getSorts().add(sort);
        DashboardQueryPlan selections = new DashboardQueryPlan();
        DashboardQuerySelection clientId = selection("clientId", "sel_client_id", null, "client.id");
        selections.getSelections().add(clientId);

        List<DashboardJoin> joins = DashboardJoinResolver.resolve(
                visualization, sale, List.of(sale, client), selections);

        assertEquals(1, joins.size());
        assertEquals("client", joins.getFirst().getTable());
        assertNotEquals("sel_client_id", joins.getFirst().getTable());
    }
}
