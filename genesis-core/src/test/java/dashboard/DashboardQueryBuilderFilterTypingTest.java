package dashboard;

import org.junit.jupiter.api.Test;
import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.TableReference;
import org.labs.genesis.dashboard.model.*;
import org.labs.genesis.dashboard.query.DashboardFilterValueType;
import org.labs.genesis.dashboard.query.DashboardQueryBuilder;
import org.labs.genesis.dashboard.query.DashboardQueryPlan;
import org.labs.genesis.dashboard.query.DashboardQuerySelection;

import java.math.BigDecimal;
import java.sql.Types;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.labs.genesis.dashboard.model.DashboardEnums.*;

class DashboardQueryBuilderFilterTypingTest {

        @Test
        void rowScopedFilterOnAggregatedColumnDoesNotResolveTheAggregateSelection() {
                TableMetadata source = sourceTable();
                DashboardVisualization visualization = visualization(
                                new DashboardField("totalAmount", "vente.montant", DashboardFieldRole.MEASURE)
                );
                visualization.getFields().getFirst().setStatistic(StatisticType.SUM);
                DashboardField averageAmount = new DashboardField(
                        "averageAmount", "vente.montant", DashboardFieldRole.MEASURE);
                averageAmount.setStatistic(StatisticType.AVG);
                visualization.getFields().add(averageAmount);
                DashboardFilter filter = new DashboardFilter(
                                "vente.montant", ">=", "5", DashboardLogicalOperator.AND
                );
                filter.setScope(DashboardFilterScope.ROW);
                visualization.getQueryOptions().getFilters().add(filter);

                DashboardQueryPlan plan = DashboardQueryBuilder.build(visualization, source, List.of(source));
                DashboardFilter normalized = (DashboardFilter) plan.getOptions().getFilters().getFirst();

                assertEquals(DashboardFilterScope.ROW, normalized.getScope());
                assertEquals("vente.montant", normalized.getColumnName());
                assertNull(normalized.getSelectionAlias());
                assertNull(normalized.getSelectionSignature());
                assertEquals(DashboardFilterValueType.DECIMAL, normalized.getNormalizedType());
                assertEquals(new BigDecimal("5"), normalized.getValue());
                assertEquals(DashboardFilterScope.ROW, filter.getScope());
                assertNull(filter.getSelectionAlias());
                assertNull(filter.getSelectionSignature());
        }

    @Test
    void normalizesNestedFilterValuesUsingPhysicalColumnMetadata() {
        TableMetadata source = sourceTable();
        DashboardVisualization visualization = visualization(
                new DashboardField("totalAmount", "vente.montant", DashboardFieldRole.MEASURE)
        );
        visualization.getFields().getFirst().setStatistic(StatisticType.SUM);

        DashboardFilter aggregateFilter = new DashboardFilter(
                "totalAmount", ">", "12.50", DashboardLogicalOperator.AND
        );
        DashboardFilter activeFilter = new DashboardFilter(
                "vente.actif", "is", "true", DashboardLogicalOperator.AND
        );
        DashboardFilter idRangeFilter = new DashboardFilter(
                "vente.id", "between", "1,3", DashboardLogicalOperator.AND
        );
        DashboardFilterGroup nested = new DashboardFilterGroup();
        nested.addChild(activeFilter);
        nested.addChild(idRangeFilter);
        DashboardFilterGroup root = new DashboardFilterGroup();
        root.addChild(aggregateFilter);
        root.addChild(nested);
        visualization.getQueryOptions().getFilters().add(root);

        DashboardQueryPlan plan = DashboardQueryBuilder.build(visualization, source, List.of(source));

        DashboardFilter planAggregate = filterAt(plan, 0, 0);
        DashboardFilter planActive = filterAt(plan, 0, 1, 0);
        DashboardFilter planIdRange = filterAt(plan, 0, 1, 1);
        assertEquals(DashboardFilterValueType.DECIMAL, planAggregate.getNormalizedType());
        assertEquals(new BigDecimal("12.50"), planAggregate.getValue());
        assertEquals(DashboardFilterValueType.BOOLEAN, planActive.getNormalizedType());
        assertEquals(Boolean.TRUE, planActive.getValue());
        assertEquals(DashboardFilterValueType.INTEGER, planIdRange.getNormalizedType());
        assertEquals(List.of(1, 3), planIdRange.getValue());

        assertEquals("12.50", aggregateFilter.getValue());
        assertEquals("true", activeFilter.getValue());
        assertEquals("1,3", idRangeFilter.getValue());
        assertNull(aggregateFilter.getNormalizedType());
    }

    @Test
    void mixedScopesCombineWithAndButNotWithOrEvenWhenNested() {
        TableMetadata source = sourceTable();
        DashboardVisualization visualization = visualization(
                new DashboardField("totalAmount", "vente.montant", DashboardFieldRole.MEASURE)
        );
        visualization.getFields().getFirst().setStatistic(StatisticType.SUM);
        DashboardFilter row = new DashboardFilter("vente.id", ">", "1", DashboardLogicalOperator.AND);
        row.setScope(DashboardFilterScope.ROW);
        DashboardFilter aggregate = aggregateFilter(visualization, ">", "5");
        visualization.getQueryOptions().getFilters().add(row);
        visualization.getQueryOptions().getFilters().add(aggregate);

        assertDoesNotThrow(() -> DashboardQueryBuilder.build(visualization, source, List.of(source)));

        DashboardFilterGroup mixedOr = new DashboardFilterGroup();
        mixedOr.setOperator(DashboardLogicalOperator.OR);
        mixedOr.addChild(row);
        mixedOr.addChild(aggregate);
        visualization.getQueryOptions().getFilters().clear();
        visualization.getQueryOptions().getFilters().add(mixedOr);
        assertThrows(IllegalArgumentException.class,
                () -> DashboardQueryBuilder.build(visualization, source, List.of(source)));

        DashboardFilterGroup nestedAnd = new DashboardFilterGroup();
        nestedAnd.setOperator(DashboardLogicalOperator.AND);
        nestedAnd.addChild(row);
        nestedAnd.addChild(aggregate);
        DashboardFilterGroup outerOr = new DashboardFilterGroup();
        outerOr.setOperator(DashboardLogicalOperator.OR);
        outerOr.addChild(nestedAnd);
        outerOr.addChild(new DashboardFilter("vente.id", "=", "3", DashboardLogicalOperator.AND));
        visualization.getQueryOptions().getFilters().clear();
        visualization.getQueryOptions().getFilters().add(outerOr);
        assertThrows(IllegalArgumentException.class,
                () -> DashboardQueryBuilder.build(visualization, source, List.of(source)));
    }

    @Test
    void aggregateScopeRequiresCurrentAggregatedSelectionIdentity() {
        TableMetadata source = sourceTable();
        DashboardVisualization visualization = visualization(
                new DashboardField("totalAmount", "vente.montant", DashboardFieldRole.MEASURE)
        );
        visualization.getFields().getFirst().setStatistic(StatisticType.SUM);
        DashboardFilter filter = new DashboardFilter("vente.montant", ">=", "5", DashboardLogicalOperator.AND);
        filter.setScope(DashboardFilterScope.AGGREGATE);
        visualization.getQueryOptions().getFilters().add(filter);
        assertThrows(IllegalArgumentException.class,
                () -> DashboardQueryBuilder.build(visualization, source, List.of(source)));

        DashboardVisualization nonAggregateVisualization = new DashboardVisualization();
        nonAggregateVisualization.setType(DashboardVisualizationType.BAR_VERTICAL);
        nonAggregateVisualization.setDataSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        nonAggregateVisualization.getFields().add(
                new DashboardField("dimension", "vente.id", DashboardFieldRole.DIMENSION));
        DashboardField sum = new DashboardField("sumAmount", "vente.montant", DashboardFieldRole.MEASURE);
        sum.setStatistic(StatisticType.SUM);
        nonAggregateVisualization.getFields().add(sum);
        DashboardQueryPlan selections = DashboardQueryBuilder.buildSelectionPlan(nonAggregateVisualization);
        DashboardQuerySelection dimension = selections.getSelections().getFirst();
        DashboardFilter nonAggregateFilter = new DashboardFilter(
                "vente.id", "=", "1", DashboardLogicalOperator.AND);
        nonAggregateFilter.setScope(DashboardFilterScope.AGGREGATE);
        nonAggregateFilter.setSelectionAlias(dimension.getAlias());
        nonAggregateFilter.setSelectionSignature(
                org.labs.genesis.dashboard.query.DashboardSelectionResolver.signature(dimension));
        nonAggregateVisualization.getQueryOptions().getFilters().add(nonAggregateFilter);
        assertThrows(IllegalArgumentException.class,
                () -> DashboardQueryBuilder.build(nonAggregateVisualization, source, List.of(source)));

        filter.setSelectionAlias("totalAmount");
        filter.setSelectionSignature("stale-signature");
        assertThrows(IllegalArgumentException.class,
                () -> DashboardQueryBuilder.build(visualization, source, List.of(source)));
    }

    private static DashboardFilter aggregateFilter(
            DashboardVisualization visualization,
            String operator,
            String value
    ) {
        DashboardQueryPlan selections = DashboardQueryBuilder.buildSelectionPlan(visualization);
        DashboardQuerySelection selection = selections.getSelections().getFirst();
        DashboardFilter filter = new DashboardFilter("vente.montant", operator, value, DashboardLogicalOperator.AND);
        filter.setScope(DashboardFilterScope.AGGREGATE);
        filter.setSelectionAlias(selection.getAlias());
        filter.setSelectionSignature(org.labs.genesis.dashboard.query.DashboardSelectionResolver.signature(selection));
        return filter;
    }

    @Test
    void filterOnAverageUsesAggregateTypeFromResolvedSelection() {
        TableMetadata source = sourceTable();
        DashboardVisualization visualization = visualization(
                new DashboardField("amountAverage", "vente.montant", DashboardFieldRole.MEASURE)
        );
        visualization.getFields().getFirst().setStatistic(StatisticType.AVG);
        visualization.getQueryOptions().getFilters().add(
                new DashboardFilter("amountAverage", ">", "7.25", DashboardLogicalOperator.AND)
        );

        DashboardQueryPlan plan = DashboardQueryBuilder.build(visualization, source, List.of(source));
        DashboardFilter filter = (DashboardFilter) plan.getOptions().getFilters().getFirst();

        assertEquals(DashboardFilterValueType.DECIMAL, filter.getNormalizedType());
        assertEquals(new BigDecimal("7.25"), filter.getValue());
        assertEquals("vente.montant", filter.getColumnName());
        assertNotNull(filter.getSelectionAlias());
    }

    @Test
    void metadataFreeBuildRejectsFiltersInsteadOfLeavingThemUntyped() {
        DashboardVisualization visualization = visualization(
                new DashboardField("id", "id", DashboardFieldRole.COLUMN)
        );
        visualization.setType(DashboardVisualizationType.TABLE);
        visualization.getQueryOptions().getFilters().add(
                new DashboardFilter("id", "is", "1", DashboardLogicalOperator.AND)
        );

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> DashboardQueryBuilder.build(visualization)
        );
        assertTrue(error.getMessage().contains("JDBC metadata"));
    }

    private static DashboardFilter filterAt(DashboardQueryPlan plan, int... path) {
        DashboardFilterNode node = plan.getOptions().getFilters().get(path[0]);
        for (int i = 1; i < path.length; i++) {
            node = ((DashboardFilterGroup) node).getChildren().get(path[i]);
        }
        return (DashboardFilter) node;
    }

    private static DashboardVisualization visualization(DashboardField field) {
        DashboardVisualization visualization = new DashboardVisualization();
        visualization.setType(DashboardVisualizationType.KPI);
        visualization.setDataSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        visualization.getFields().add(field);
        return visualization;
    }

    private static TableMetadata sourceTable() {
        TableMetadata table = new TableMetadata();
        table.setTableName("vente");
        table.setTableReference(new TableReference("issue-test", "public", "vente"));
        table.setColumns(new ColumnMetadata[]{
                column("id", "id", Integer.class.getName(), Types.INTEGER, "INTEGER"),
                column("actif", "actif", Boolean.class.getName(), Types.BOOLEAN, "BOOLEAN"),
                column("montant", "montant", BigDecimal.class.getName(), Types.NUMERIC, "NUMERIC")
        });
        return table;
    }

    private static ColumnMetadata column(
            String property,
            String physical,
            String javaType,
            int jdbcType,
            String jdbcTypeName
    ) {
        ColumnMetadata column = new ColumnMetadata();
        column.setName(property);
        column.setReferencedColumn(physical);
        column.setType(javaType);
        column.setColumnType(jdbcTypeName);
        column.setJdbcDataType(jdbcType);
        column.setJdbcTypeName(jdbcTypeName);
        if (jdbcType == Types.NUMERIC) {
            column.setNumeric(true);
            column.setNumericWithPrecision(true);
        }
        return column;
    }
}
