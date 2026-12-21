package dashboard;

import org.junit.jupiter.api.Test;
import org.labs.genesis.config.Constantes;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.TableReference;
import org.labs.genesis.dashboard.model.*;
import org.labs.genesis.dashboard.query.*;
import org.labs.genesis.dashboard.technology.springmvc.query.SpringMvcDashboardQueryRenderer;

import static org.junit.jupiter.api.Assertions.*;
import static org.labs.genesis.dashboard.model.DashboardEnums.*;

class SpringMvcDashboardPhysicalNamesRendererTest {
    @Test
    void resolvesFiltersAndSortsForSameColumnAggregatesBySelectionAlias() {
        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.setDatabaseId(Constantes.PostgreSQL_ID);
        plan.setSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        plan.getSelections().add(aggregateSelection("sumMetric", StatisticType.SUM));
        plan.getSelections().add(aggregateSelection("averageMetric", StatisticType.AVG));

        DashboardFilter sumFilter = new DashboardFilter("vente.montant", ">", 100, DashboardLogicalOperator.AND);
        sumFilter.setSelectionAlias("sumMetric");
        DashboardFilter averageFilter = new DashboardFilter("vente.montant", "<", 50, DashboardLogicalOperator.AND);
        averageFilter.setSelectionAlias("averageMetric");
        plan.getOptions().getFilters().addAll(java.util.List.of(sumFilter, averageFilter));
        DashboardSort sumSort = new DashboardSort("vente.montant", DashboardSortDirection.DESC);
        sumSort.setSelectionAlias("sumMetric");
        DashboardSort averageSort = new DashboardSort("vente.montant", DashboardSortDirection.ASC);
        averageSort.setSelectionAlias("averageMetric");
        plan.getOptions().getSorts().addAll(java.util.List.of(sumSort, averageSort));

        var rendered = SpringMvcDashboardQueryRenderer.render(plan);

        assertTrue(rendered.getSql().contains("HAVING (SUM(\"vente\".\"montant\") > ?1) AND AVG(\"vente\".\"montant\") < ?2"),
                rendered.getSql());
        assertTrue(rendered.getSql().contains(
                "ORDER BY SUM(\"vente\".\"montant\") DESC, AVG(\"vente\".\"montant\") ASC"), rendered.getSql());
    }

    private static DashboardQuerySelection aggregateSelection(String alias, StatisticType statistic) {
        DashboardQuerySelection selection = new DashboardQuerySelection();
        selection.setKey(alias);
        selection.setColumnName("vente.montant");
        selection.setAlias(alias);
        selection.setStatisticExpression(new DashboardStatisticExpression(statistic, "vente.montant", alias, false));
        return selection;
    }

    @Test
    void resolvesPhysicalNamesAndAliasesAcrossEveryQueryClause() {
        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.setDatabaseId(Constantes.PostgreSQL_ID);
        plan.setSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        plan.setSourceReference(new TableReference("issue_2", "sales", "vente"));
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
        client.setTableReference(new TableReference("issue_2", "sales", "client_final"));
        client.setType(DashboardJoinType.LEFT);
        client.getConditions().add(new DashboardJoinCondition("vente", "client_id", "client_final", "id"));
        plan.getJoins().add(client);
        DashboardJoin territory = new DashboardJoin();
        territory.setTable("region_finale");
        territory.setTableReference(new TableReference("issue_2", "sales", "region_finale"));
        territory.setType(DashboardJoinType.LEFT);
        territory.getConditions().add(new DashboardJoinCondition("client_final", "region_id", "region_finale", "id"));
        plan.getJoins().add(territory);

        plan.getOptions().getFilters().add(new DashboardFilter("region_finale.nom_region", "is", "Nord", DashboardLogicalOperator.AND));
        plan.getOptions().getFilters().add(new DashboardFilter("total", ">", 100, DashboardLogicalOperator.AND));
        plan.getOptions().getSorts().add(new DashboardSort("region", DashboardSortDirection.DESC));

        var rendered = SpringMvcDashboardQueryRenderer.render(plan);
        String sql = rendered.getSql();

        assertTrue(sql.contains("FROM \"sales\".\"vente\""), sql);
        assertTrue(sql.contains("LEFT JOIN \"sales\".\"client_final\""), sql);
        assertTrue(sql.contains("\"vente\".\"client_id\" = \"client_final\".\"id\""), sql);
        assertTrue(sql.contains("LEFT JOIN \"sales\".\"region_finale\""), sql);
        assertTrue(sql.contains("\"client_final\".\"region_id\" = \"region_finale\".\"id\""), sql);
        assertTrue(sql.contains("SELECT \"region_finale\".\"nom_region\" AS \"region\""), sql);
        assertTrue(sql.contains("WHERE \"region_finale\".\"nom_region\" = ?1"), sql);
        assertTrue(sql.contains("GROUP BY \"region_finale\".\"nom_region\""), sql);
        assertTrue(sql.contains("HAVING SUM(\"vente\".\"montant\") > ?2"), sql);
        assertTrue(sql.contains("ORDER BY \"region_finale\".\"nom_region\" DESC"), sql);
        assertEquals(java.util.List.of("Nord", 100), rendered.getParameters());
        assertEquals(java.util.List.of("region", "total"), rendered.getAliases());
    }
}
