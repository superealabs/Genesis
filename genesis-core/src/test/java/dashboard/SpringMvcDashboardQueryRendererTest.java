package dashboard;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.labs.genesis.config.Constantes;
import org.labs.genesis.dashboard.model.DashboardFilter;
import org.labs.genesis.dashboard.model.DashboardSort;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardLogicalOperator;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardSortDirection;
import org.labs.genesis.dashboard.model.DashboardDataSource;
import org.labs.genesis.dashboard.model.DashboardEnums;
import org.labs.genesis.dashboard.query.DashboardQuerySelection;
import org.labs.genesis.dashboard.query.DashboardQueryPlan;
import org.labs.genesis.dashboard.query.DashboardSelectionAliases;
import org.labs.genesis.dashboard.query.DashboardSqlIdentifiers;
import org.labs.genesis.dashboard.query.DashboardStatisticExpression;
import org.labs.genesis.dashboard.technology.springmvc.query.SpringMvcDashboardQueryRenderer;
import org.labs.genesis.dashboard.technology.springmvc.query.SpringMvcRenderedQuery;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class SpringMvcDashboardQueryRendererTest {
    @Test
    void rendersSimpleAggregatedQuery() {

        DashboardQueryPlan plan =
                new DashboardQueryPlan();

        plan.setSource(
                new DashboardDataSource(
                        "commande",
                        DashboardEnums.DashboardSourceType.TABLE
                )
        );

        DashboardQuerySelection dimension =
                new DashboardQuerySelection();

        dimension.setColumnName(
                "commande.statut"
        );

        dimension.setAlias(
                "xAxis"
        );

        DashboardStatisticExpression statistic =
                new DashboardStatisticExpression(
                        DashboardEnums.StatisticType.SUM,
                        "commande.montant",
                        "yAxis",
                        false
                );

        DashboardQuerySelection measure =
                new DashboardQuerySelection();

        measure.setColumnName(
                "commande.montant"
        );

        measure.setAlias(
                "yAxis"
        );

        measure.setStatisticExpression(
                statistic
        );

        plan.getSelections()
                .add(dimension);

        plan.getSelections()
                .add(measure);

        plan.getGroupBy()
                .add(
                        "commande.statut"
                );

        SpringMvcRenderedQuery query =
                SpringMvcDashboardQueryRenderer.render(
                        plan
                );

        assertEquals(
                "SELECT \"commande\".\"statut\" AS \"xAxis\", "
                        + "SUM(\"commande\".\"montant\") AS \"yAxis\" "
                        + "FROM \"commande\" "
                        + "GROUP BY \"commande\".\"statut\"",
                query.getSql()
        );

        assertEquals(
                List.of(
                        "xAxis",
                        "yAxis"
                ),
                query.getAliases()
        );
    }

    @Test
    void rendersThePlanAliasesInSelectionOrderWithoutReassigningThem() {
        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.setSource(new DashboardDataSource("vente", DashboardEnums.DashboardSourceType.TABLE));
        plan.getSelections().add(selection("id", "vente.id"));
        plan.getSelections().add(selection("id", "client.id"));
        DashboardSelectionAliases.assign(plan);
        List<String> assignedAliases = plan.getSelections().stream()
                .map(DashboardQuerySelection::getAlias)
                .toList();

        SpringMvcRenderedQuery rendered = SpringMvcDashboardQueryRenderer.render(plan);

        assertEquals(assignedAliases, rendered.getAliases());
        int first = rendered.getSql().indexOf("AS \"" + assignedAliases.get(0) + "\"");
        int second = rendered.getSql().indexOf("AS \"" + assignedAliases.get(1) + "\"");
        assertTrue(first >= 0 && second > first, rendered.getSql());
        assertEquals(assignedAliases,
                plan.getSelections().stream().map(DashboardQuerySelection::getAlias).toList());
    }

    @Test
    void quotesSelectionAliasesForEverySupportedSpringMvcDialect() {
        List<Integer> dialects = List.of(
                Constantes.PostgreSQL_ID,
                Constantes.MySQL_ID,
                Constantes.Oracle_ID,
                Constantes.SQL_Server_ID);
        for (int databaseId : dialects) {
            DashboardQueryPlan plan = new DashboardQueryPlan();
            plan.setDatabaseId(databaseId);
            plan.setSource(new DashboardDataSource("vente", DashboardEnums.DashboardSourceType.TABLE));
            DashboardQuerySelection selection = selection("selection", "vente.id");
            selection.setAlias("xAxis");
            plan.getSelections().add(selection);

            String expectedAlias = new DashboardSqlIdentifiers(databaseId).quote("xAxis");
            String sql = SpringMvcDashboardQueryRenderer.render(plan).getSql();

            assertTrue(sql.contains(" AS " + expectedAlias), sql);
        }
    }

    @ParameterizedTest
    @EnumSource(value = DashboardEnums.StatisticType.class, names = "NONE", mode = EnumSource.Mode.EXCLUDE)
    void rendersEveryAggregateWithSelectAliasPhysicalHavingExpressionAndTargetedSort(
            DashboardEnums.StatisticType statistic) {
        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.setSource(new DashboardDataSource("vente", DashboardEnums.DashboardSourceType.TABLE));
        DashboardQuerySelection selection = selection("metric", "vente.montant");
        selection.setAlias("metric");
        selection.setStatisticExpression(
                new DashboardStatisticExpression(statistic, "vente.montant", "metric", false));
        plan.getSelections().add(selection);
        DashboardFilter filter = new DashboardFilter(
                "vente.montant", ">", 25, DashboardLogicalOperator.AND);
        filter.setSelectionAlias("metric");
        plan.getOptions().getFilters().add(filter);
        DashboardSort sort = new DashboardSort("vente.montant", DashboardSortDirection.DESC);
        sort.setSelectionAlias("metric");
        plan.getOptions().getSorts().add(sort);

        String expression = switch (statistic) {
            case COUNT -> "COUNT(\"vente\".\"montant\")";
            case COUNT_DISTINCT -> "COUNT(DISTINCT \"vente\".\"montant\")";
            case SUM -> "SUM(\"vente\".\"montant\")";
            case AVG -> "AVG(\"vente\".\"montant\")";
            case MIN -> "MIN(\"vente\".\"montant\")";
            case MAX -> "MAX(\"vente\".\"montant\")";
            case NONE -> throw new IllegalStateException("Excluded");
        };
        String sql = SpringMvcDashboardQueryRenderer.render(plan).getSql();

        assertTrue(sql.contains(expression + " AS \"metric\""), sql);
        assertTrue(sql.contains("HAVING " + expression + " > ?1"), sql);
        assertTrue(sql.contains("ORDER BY " + expression + " DESC"), sql);
        assertFalse(sql.contains("HAVING \"metric\""), sql);
    }

    @Test
    void rendersCountStarWithItsAlias() {
        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.setSource(new DashboardDataSource("vente", DashboardEnums.DashboardSourceType.TABLE));
        plan.setRowStatistic(new DashboardStatisticExpression(
                DashboardEnums.StatisticType.COUNT, null, "row_count", true));

        assertTrue(SpringMvcDashboardQueryRenderer.render(plan).getSql()
                .contains("SELECT COUNT(*) AS \"row_count\""));
    }

    private static DashboardQuerySelection selection(String key, String column) {
        DashboardQuerySelection selection = new DashboardQuerySelection();
        selection.setKey(key);
        selection.setColumnName(column);
        return selection;
    }
}