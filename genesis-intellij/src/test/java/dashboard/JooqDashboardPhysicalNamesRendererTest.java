package dashboard;

import org.jooq.Condition;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.TableReference;
import org.labs.genesis.dashboard.model.*;
import org.labs.genesis.dashboard.query.*;
import org.labs.genesis.forms.renderer.provider.FilterConditionBuilder;
import org.labs.genesis.forms.renderer.provider.JooqDashboardQueryRenderer;
import org.mockito.MockMakers;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Types;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.labs.genesis.dashboard.model.DashboardEnums.*;

class JooqDashboardPhysicalNamesRendererTest {
    private static final Map<String, JdbcType> TYPES = Map.of(
            "montant", new JdbcType("numeric", Types.NUMERIC),
            "active", new JdbcType("boolean", Types.BOOLEAN),
            "nom_region", new JdbcType("varchar", Types.VARCHAR),
            "jour", new JdbcType("date", Types.DATE),
            "heure", new JdbcType("time", Types.TIME),
            "cree_le", new JdbcType("timestamp", Types.TIMESTAMP));

    private record JdbcType(String typeName, int type) { }

    private static Connection connectionWithJdbcTypes() throws Exception {
        Connection connection = mock(Connection.class, withSettings().mockMaker(MockMakers.PROXY));
        DatabaseMetaData metadata = mock(DatabaseMetaData.class, withSettings().mockMaker(MockMakers.PROXY));
        when(connection.getMetaData()).thenReturn(metadata);
        when(metadata.getDatabaseProductName()).thenReturn("PostgreSQL");
        when(metadata.getColumns(any(), any(), anyString(), anyString())).thenAnswer(invocation -> {
            String table = invocation.getArgument(2);
            String column = invocation.getArgument(3);
            JdbcType type = TYPES.get(column);
            ResultSet rows = mock(ResultSet.class, withSettings().mockMaker(MockMakers.PROXY));
            when(rows.next()).thenReturn(type != null, false);
            if (type != null) {
                when(rows.getString("TABLE_NAME")).thenReturn(table);
                when(rows.getString("COLUMN_NAME")).thenReturn(column);
                when(rows.getString("TABLE_SCHEM")).thenReturn("sales");
                when(rows.getString("TABLE_CAT")).thenReturn(null);
                when(rows.getString("TYPE_NAME")).thenReturn(type.typeName());
                when(rows.getInt("DATA_TYPE")).thenReturn(type.type());
            }
            return rows;
        });
        return connection;
    }

    private static DashboardQueryPlan plan() {
        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.setSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        plan.setSourceReference(new TableReference(null, "sales", "vente"));
        DashboardQuerySelection region = new DashboardQuerySelection();
        region.setColumnName("region_finale.nom_region");
        region.setAlias("region");
        plan.getSelections().add(region);
        DashboardQuerySelection total = new DashboardQuerySelection();
        total.setColumnName("vente.montant");
        total.setAlias("total");
        total.setStatisticExpression(new DashboardStatisticExpression(StatisticType.SUM, "vente.montant", "total", false));
        plan.getSelections().add(total);
        plan.getGroupBy().add("region_finale.nom_region");

        DashboardJoin client = new DashboardJoin();
        client.setTable("client_final");
        client.setTableReference(new TableReference(null, "sales", "client_final"));
        client.setType(DashboardJoinType.LEFT);
        client.getConditions().add(new DashboardJoinCondition("vente", "client_id", "client_final", "id"));
        plan.getJoins().add(client);
        DashboardJoin territory = new DashboardJoin();
        territory.setTable("region_finale");
        territory.setTableReference(new TableReference(null, "sales", "region_finale"));
        territory.setType(DashboardJoinType.LEFT);
        territory.getConditions().add(new DashboardJoinCondition("client_final", "region_id", "region_finale", "id"));
        plan.getJoins().add(territory);

        plan.getOptions().getFilters().add(new DashboardFilter("vente.active", "is", "true", DashboardLogicalOperator.AND));
        plan.getOptions().getFilters().add(new DashboardFilter("vente.montant", ">=", "25", DashboardLogicalOperator.AND));
        plan.getOptions().getFilters().add(new DashboardFilter("total", ">", "100", DashboardLogicalOperator.AND));
        plan.getOptions().getSorts().add(new DashboardSort("region", DashboardSortDirection.DESC));
        plan.getOptions().getSorts().add(new DashboardSort("total", DashboardSortDirection.DESC));
        return plan;
    }

    @Test
    void rendersPhysicalNamesInAllClausesWithoutCastingCoercedJoinFields() throws Exception {
        Connection connection = connectionWithJdbcTypes();
        String sql = new JooqDashboardQueryRenderer(connection, DSL.using(SQLDialect.POSTGRES))
                .render(plan()).getSQL().toLowerCase(java.util.Locale.ROOT);

        assertTrue(sql.contains("from \"sales\".\"vente\""), sql);
        assertTrue(sql.contains("left outer join \"sales\".\"client_final\""), sql);
        assertTrue(sql.contains("\"vente\".\"client_id\" = \"client_final\".\"id\""), sql);
        assertTrue(sql.contains("left outer join \"sales\".\"region_finale\""), sql);
        assertTrue(sql.contains("\"client_final\".\"region_id\" = \"region_finale\".\"id\""), sql);
        assertTrue(sql.contains("select \"region_finale\".\"nom_region\" as \"region\""), sql);
        assertTrue(sql.contains("where"), sql);
        assertTrue(sql.contains("\"vente\".\"active\" = ?"), sql);
        assertTrue(sql.contains("sum(\"vente\".\"montant\") >= ?"), sql);
        assertTrue(sql.contains("group by \"region_finale\".\"nom_region\""), sql);
        assertTrue(sql.contains("having (sum(\"vente\".\"montant\") >= ? and sum(\"vente\".\"montant\") > ?)"), sql);
        assertTrue(sql.contains("order by"), sql);
        assertFalse(sql.contains("cast("), sql);
    }

    @Test
    void resolvesNumericTextBooleanAndTemporalFilterTypesFromJdbc() throws Exception {
        Connection connection = connectionWithJdbcTypes();
        FilterConditionBuilder builder = new FilterConditionBuilder(connection);
        TableReference table = new TableReference(null, "sales", "vente");

        Condition numeric = builder.build(DSL.field("\"montant\""), table, "montant", ">", "25");
        Condition bool = builder.build(DSL.field("\"active\""), table, "active", "is", "true");
        Condition text = builder.build(DSL.field("\"nom_region\""), table, "nom_region", "is", "Nord");
        Condition date = builder.build(DSL.field("\"jour\""), table, "jour", "is", "2026-12-21");
        Condition time = builder.build(DSL.field("\"heure\""), table, "heure", "is", "14:30");
        Condition timestamp = builder.build(DSL.field("\"cree_le\""), table, "cree_le", "is", "2026-12-21 14:30:00");

        var dsl = DSL.using(SQLDialect.POSTGRES);
        assertTrue(dsl.renderInlined(numeric).contains("> 25"), dsl.renderInlined(numeric));
        assertTrue(dsl.renderInlined(bool).contains("= true"), dsl.renderInlined(bool));
        assertTrue(dsl.renderInlined(text).contains("= 'Nord'"), dsl.renderInlined(text));
        assertTrue(dsl.renderInlined(date).contains("2026-12-21"), dsl.renderInlined(date));
        assertTrue(dsl.renderInlined(time).contains("14:30:00"), dsl.renderInlined(time));
        assertTrue(dsl.renderInlined(timestamp).contains("2026-12-21"), dsl.renderInlined(timestamp));
    }

    @Test
    void failsExplicitlyWhenJdbcCannotResolveFilterColumnType() throws Exception {
        Connection connection = connectionWithJdbcTypes();
        FilterConditionBuilder builder = new FilterConditionBuilder(connection);
        var error = assertThrows(IllegalArgumentException.class, () -> builder.build(
                DSL.field("\"unknown\""), new TableReference(null, "sales", "vente"),
                "unknown", "is", "value"));
        assertTrue(error.getMessage().contains("JDBC column not found"));
    }

    @ParameterizedTest
    @EnumSource(value = StatisticType.class, names = "NONE", mode = EnumSource.Mode.EXCLUDE)
    void rendersEachSupportedAggregateWithSelectAliasHavingExpressionAndAggregateSort(StatisticType statistic) throws Exception {
        Connection connection = connectionWithJdbcTypes();
        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.setSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        DashboardQuerySelection selection = new DashboardQuerySelection();
        selection.setColumnName("vente.montant");
        selection.setAlias("metric");
        selection.setStatisticExpression(new DashboardStatisticExpression(statistic, "vente.montant", "metric", false));
        plan.getSelections().add(selection);
        plan.getOptions().getFilters().add(new DashboardFilter("metric", ">", "25", DashboardLogicalOperator.AND));
        plan.getOptions().getSorts().add(new DashboardSort("metric", DashboardSortDirection.DESC));

        String sql = new JooqDashboardQueryRenderer(connection, DSL.using(SQLDialect.POSTGRES))
                .render(plan).getSQL().toLowerCase(java.util.Locale.ROOT);
        String aggregate = switch (statistic) {
            case COUNT -> "count(\"vente\".\"montant\")";
            case COUNT_DISTINCT -> "count(distinct \"vente\".\"montant\")";
            case SUM -> "sum(\"vente\".\"montant\")";
            case AVG -> "avg(\"vente\".\"montant\")";
            case MIN -> "min(\"vente\".\"montant\")";
            case MAX -> "max(\"vente\".\"montant\")";
            case NONE -> throw new IllegalStateException("Excluded");
        };

        assertTrue(sql.contains(aggregate + " as \"metric\""), sql);
        assertTrue(sql.contains("having " + aggregate + " > ?"), sql);
        assertTrue(sql.contains("order by " + aggregate + " desc"), sql);
        assertFalse(sql.contains("having \"metric\""), sql);
        assertFalse(sql.contains("cast("), sql);
    }

    @Test
    void rendersKpiCountStarWithAliasAndUnaliasedAggregateWithoutInventingAliases() throws Exception {
        Connection connection = connectionWithJdbcTypes();
        DashboardQueryPlan kpi = new DashboardQueryPlan();
        kpi.setSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        kpi.setRowStatistic(new DashboardStatisticExpression(StatisticType.COUNT, null, "row_count", true));
        String kpiSql = new JooqDashboardQueryRenderer(connection, DSL.using(SQLDialect.POSTGRES))
                .render(kpi).getSQL().toLowerCase(java.util.Locale.ROOT);
        assertTrue(kpiSql.contains("select count(*) as \"row_count\""), kpiSql);

        DashboardQueryPlan unaliased = new DashboardQueryPlan();
        unaliased.setSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        DashboardQuerySelection selection = new DashboardQuerySelection();
        selection.setColumnName("vente.montant");
        selection.setStatisticExpression(new DashboardStatisticExpression(StatisticType.SUM, "vente.montant", null, false));
        unaliased.getSelections().add(selection);
        String sql = new JooqDashboardQueryRenderer(connection, DSL.using(SQLDialect.POSTGRES))
                .render(unaliased).getSQL().toLowerCase(java.util.Locale.ROOT);
        assertTrue(sql.contains("select sum(\"vente\".\"montant\") from"), sql);
        assertFalse(sql.contains(" as "), sql);
    }
}
