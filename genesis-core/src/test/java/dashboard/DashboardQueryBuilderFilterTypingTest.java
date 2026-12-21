package dashboard;

import org.junit.jupiter.api.Test;
import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.TableReference;
import org.labs.genesis.dashboard.model.*;
import org.labs.genesis.dashboard.query.DashboardFilterValueType;
import org.labs.genesis.dashboard.query.DashboardQueryBuilder;
import org.labs.genesis.dashboard.query.DashboardQueryPlan;

import java.math.BigDecimal;
import java.sql.Types;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.labs.genesis.dashboard.model.DashboardEnums.*;

class DashboardQueryBuilderFilterTypingTest {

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
