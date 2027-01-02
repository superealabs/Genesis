package dashboard;

import org.junit.jupiter.api.Test;
import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.connexion.model.ForeignKeyMetadata;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.ColumnPair;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.TableReference;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.dashboard.model.*;
import org.labs.genesis.dashboard.query.DashboardFilterValueType;
import org.labs.genesis.dashboard.query.DashboardQueryBuilder;
import org.labs.genesis.dashboard.query.DashboardQueryPlan;

import java.math.BigDecimal;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.labs.genesis.dashboard.model.DashboardEnums.*;

class DashboardTypedFiltersQueryBuilderTest {

    @Test
    void normalizesFiltersRecursivelyAndPreservesGroupRelationsAndRawConfiguration() {
        TableMetadata source = source();
        DashboardVisualization config = config();
        DashboardFilter id = new DashboardFilter("sale.id", ">", "10", DashboardLogicalOperator.AND);
        DashboardFilter amount = new DashboardFilter("totalAmount", ">", "12.30", DashboardLogicalOperator.OR);
        amount.setSelectionSignature(null);
        DashboardFilterGroup inner = new DashboardFilterGroup();
        inner.setOperator(DashboardLogicalOperator.AND);
        inner.addChild(id);
        inner.addChild(amount);
        DashboardFilterGroup root = new DashboardFilterGroup();
        root.setOperator(DashboardLogicalOperator.AND);
        root.addChild(inner);
        config.getQueryOptions().getFilters().add(root);

        DashboardQueryPlan plan = DashboardQueryBuilder.build(config, source, List.of(source));

        DashboardFilterGroup normalizedRoot = (DashboardFilterGroup) plan.getOptions().getFilters().getFirst();
        DashboardFilterGroup normalizedInner = (DashboardFilterGroup) normalizedRoot.getChildren().getFirst();
        DashboardFilter normalizedId = (DashboardFilter) normalizedInner.getChildren().get(0);
        DashboardFilter normalizedAmount = (DashboardFilter) normalizedInner.getChildren().get(1);
        assertEquals(DashboardLogicalOperator.AND, normalizedRoot.getOperator());
        assertEquals(DashboardLogicalOperator.AND, normalizedInner.getOperator());
        assertEquals(10, normalizedId.getValue());
        assertEquals(DashboardFilterValueType.INTEGER, normalizedId.getNormalizedType());
        assertEquals(new BigDecimal("12.30"), normalizedAmount.getValue());
        assertEquals(DashboardFilterValueType.DECIMAL, normalizedAmount.getNormalizedType());
        assertEquals("sale.id", normalizedId.getColumnName());
        assertNotNull(normalizedAmount.getSelectionAlias());
        assertEquals("totalAmount", amount.getColumnName());
        assertEquals("12.30", amount.getValue());
        assertEquals("sale.id", id.getColumnName());
        assertEquals("10", id.getValue());
    }

    @Test
    void singleTableAndAvailableTablesOverloadsBothTypeFilters() {
        TableMetadata source = source();
        DashboardVisualization singleTable = config();
        singleTable.getQueryOptions().getFilters().add(
                new DashboardFilter("id", "is", "42", DashboardLogicalOperator.AND));
        DashboardVisualization withCatalog = config();
        withCatalog.getQueryOptions().getFilters().add(
                new DashboardFilter("id", "is", "42", DashboardLogicalOperator.AND));

        DashboardQueryPlan singlePlan = DashboardQueryBuilder.build(singleTable, source);
        DashboardQueryPlan multiPlan = DashboardQueryBuilder.build(withCatalog, source, List.of(source));

        for (DashboardQueryPlan plan : List.of(singlePlan, multiPlan)) {
            DashboardFilter filter = (DashboardFilter) plan.getOptions().getFilters().getFirst();
            assertEquals(42, filter.getValue());
            assertEquals(DashboardFilterValueType.INTEGER, filter.getNormalizedType());
        }
    }

    @Test
    void invalidFilterValuesFailDuringPlanConstruction() {
        TableMetadata source = source();
        DashboardVisualization config = config();
        config.getQueryOptions().getFilters().add(
                new DashboardFilter("sale.id", ">", "not-an-integer", DashboardLogicalOperator.AND));

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> DashboardQueryBuilder.build(config, source, List.of(source))
        );
        assertTrue(error.getMessage().contains("Invalid dashboard filter value"));
        assertEquals("not-an-integer", ((DashboardFilter) config.getQueryOptions().getFilters().getFirst()).getValue());
    }

    @Test
    void normalizesDateOnlyForTimestampFilterAndContextualizesInvalidValue() {
        TableMetadata source = source();
        source.setColumns(new ColumnMetadata[]{
                column("id", "id", Types.INTEGER, "INTEGER"),
                column("amount", "amount", Types.NUMERIC, "NUMERIC"),
                column("dateVente", "date_vente", Types.TIMESTAMP, "TIMESTAMP")
        });
        DashboardVisualization config = config();
        config.getQueryOptions().getFilters().add(
                new DashboardFilter("dateVente", ">=", "2026-01-01", DashboardLogicalOperator.AND));

        DashboardQueryPlan plan = DashboardQueryBuilder.build(config, source, List.of(source));
        DashboardFilter normalized = (DashboardFilter) plan.getOptions().getFilters().getFirst();
        assertEquals(DashboardFilterValueType.DATETIME, normalized.getNormalizedType());
        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), normalized.getValue());

        config.getQueryOptions().getFilters().clear();
        config.getQueryOptions().getFilters().add(
                new DashboardFilter("dateVente", "=", "2026-02-30", DashboardLogicalOperator.AND));
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> DashboardQueryBuilder.build(config, source, List.of(source))
        );
        assertTrue(error.getMessage().contains("dateVente"));
        assertTrue(error.getMessage().contains("2026-02-30"));
    }

    @Test
    void resolvesRelatedPhysicalColumnWithoutTreatingSelectionAliasAsJdbcColumn() {
        TableMetadata source = source();
        TableMetadata client = new TableMetadata();
        client.setTableName("client_final");
        client.setTableReference(new TableReference("issue-test", "public", "client_final"));
        client.setColumns(new ColumnMetadata[]{
                column("id", "id", Types.INTEGER, "INTEGER"),
                column("displayName", "display_name", Types.VARCHAR, "VARCHAR")
        });
        source.setForeignKeys(List.of(new ForeignKeyMetadata(
                "fk_sale_client", source.getTableReference(), client.getTableReference(),
                List.of(new ColumnPair(1, "client_id", "id"))
        )));
        DashboardVisualization config = config();
        config.getQueryOptions().getFilters().add(
                new DashboardFilter("clientFinal.displayName", "contains", "Al", DashboardLogicalOperator.AND));

        DashboardQueryPlan plan = DashboardQueryBuilder.build(config, source, List.of(source, client));
        DashboardFilter normalized = (DashboardFilter) plan.getOptions().getFilters().getFirst();

        assertEquals("client_final.display_name", normalized.getColumnName());
        assertNull(normalized.getSelectionAlias());
        assertEquals(DashboardFilterValueType.TEXT, normalized.getNormalizedType());
        assertEquals("Al", normalized.getValue());
        assertEquals(List.of("client_final"), plan.getJoins().stream().map(join -> join.getTable()).toList());
    }

    private static DashboardVisualization config() {
        DashboardVisualization visualization = new DashboardVisualization();
        visualization.setType(DashboardVisualizationType.KPI);
        visualization.setDataSource(new DashboardDataSource("sale", DashboardSourceType.TABLE));
        DashboardField amount = new DashboardField("totalAmount", "amount", DashboardFieldRole.MEASURE);
        amount.setStatistic(StatisticType.SUM);
        visualization.getFields().add(amount);
        return visualization;
    }

    private static TableMetadata source() {
        TableMetadata table = new TableMetadata();
        table.setTableName("sale");
        table.setTableReference(new TableReference("issue-test", "public", "sale"));
        table.setColumns(new ColumnMetadata[]{
                column("id", "id", Types.INTEGER, "INTEGER"),
                column("amount", "amount", Types.NUMERIC, "NUMERIC"),
                column("clientId", "client_id", Types.INTEGER, "INTEGER")
        });
        return table;
    }

    private static ColumnMetadata column(String property, String physical, int jdbcType, String jdbcTypeName) {
        ColumnMetadata column = new ColumnMetadata();
        column.setName(property);
        column.setReferencedColumn(physical);
        column.setType(jdbcType == Types.NUMERIC ? BigDecimal.class.getName() : Integer.class.getName());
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
