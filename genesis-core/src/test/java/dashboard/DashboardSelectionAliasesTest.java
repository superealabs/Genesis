package dashboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.DeserializationFeature;
import org.junit.jupiter.api.Test;
import org.labs.genesis.dashboard.model.DashboardDataSource;
import org.labs.genesis.dashboard.model.DashboardField;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardFieldRole;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardSourceType;
import org.labs.genesis.dashboard.model.DashboardEnums.StatisticType;
import org.labs.genesis.dashboard.model.DashboardVisualization;
import org.labs.genesis.dashboard.query.DashboardQueryBuilder;
import org.labs.genesis.dashboard.query.DashboardQueryPlan;
import org.labs.genesis.dashboard.query.DashboardQuerySelection;
import org.labs.genesis.dashboard.query.DashboardSelectionAliases;
import org.labs.genesis.dashboard.query.DashboardStatisticExpression;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DashboardSelectionAliasesTest {

    @Test
    void assignsDistinctAliasesToHomonymousColumnsAndPreservesUniqueKeys() {
        DashboardQueryPlan plan = plan(
                selection("id", "vente.id"),
                selection("id", "client.id"));
        DashboardSelectionAliases.assign(plan);

        assertNotEquals(plan.getSelections().get(0).getAlias(), plan.getSelections().get(1).getAlias());
        DashboardQueryPlan unique = plan(selection("id", "vente.id"));
        DashboardSelectionAliases.assign(unique);
        assertEquals("id", unique.getSelections().getFirst().getAlias());
    }

    @Test
    void keepsRepeatedSelectionsAndSeparatesAggregatesOfTheSameColumn() {
        DashboardQueryPlan repeated = plan(
                selection("id", "vente.id"),
                selection("id", "vente.id"));
        DashboardSelectionAliases.assign(repeated);
        assertEquals(2, repeated.getSelections().size());
        assertNotEquals(repeated.getSelections().get(0).getAlias(), repeated.getSelections().get(1).getAlias());

        DashboardQueryPlan aggregates = plan(
                aggregate("montant", "vente.montant", StatisticType.SUM),
                aggregate("montant", "vente.montant", StatisticType.AVG));
        DashboardSelectionAliases.assign(aggregates);
        assertNotEquals(aggregates.getSelections().get(0).getAlias(), aggregates.getSelections().get(1).getAlias());
        assertEquals(aggregates.getSelections().get(0).getAlias(),
                aggregates.getSelections().get(0).getStatisticExpression().getAlias());
        assertEquals(aggregates.getSelections().get(1).getAlias(),
                aggregates.getSelections().get(1).getStatisticExpression().getAlias());
    }

    @Test
    void retainsExistingSimpleLogicalKeys() {
        DashboardQueryPlan plan = plan(
                selection("dimension", "vente.region"),
                selection("measure", "vente.montant"),
                selection("xAxis", "vente.x_value"),
                selection("yAxis", "vente.y_value"),
                selection("labelColumn", "vente.label"));
        DashboardSelectionAliases.assign(plan);

        assertEquals(List.of("dimension", "measure", "xAxis", "yAxis", "labelColumn"),
                plan.getSelections().stream().map(DashboardQuerySelection::getAlias).toList());
    }

    @Test
    void assignmentIsDeterministicAcrossPlansAndJsonRoundTrips() throws Exception {
        DashboardQueryPlan first = collisionPlan();
        DashboardSelectionAliases.assign(first);
        List<String> expected = aliases(first);

        DashboardQueryPlan second = collisionPlan();
        DashboardSelectionAliases.assign(second);
        assertEquals(expected, aliases(second));

        ObjectMapper mapper = new ObjectMapper();
        mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        String json = mapper.writeValueAsString(first);
        DashboardQueryPlan restored = mapper.readValue(json, DashboardQueryPlan.class);
        DashboardSelectionAliases.assign(restored);
        assertEquals(expected, aliases(restored));
        assertEquals(json, mapper.writeValueAsString(restored));
    }

    @Test
    void resolvesCaseSpecialCharacterReservedNameAndTruncationCollisions() {
        DashboardQueryPlan plan = plan(
                selection("ID", "vente.MixedId"),
                selection("id", "client.id"),
                selection("id", "vente.\"Long Column.With$Special Characters And A Long Name\""),
                selection("id", "client.\"Long Column.With$Special Characters And A Long Name\""),
                selection("sel_vente_id", "archive.id"),
                selection("id", "vente.id"),
                selection("id", "vente." + "x".repeat(90)),
                selection("id", "client." + "x".repeat(90)));
        DashboardSelectionAliases.assign(plan);

        List<String> aliases = aliases(plan);
        Set<String> normalized = new HashSet<>();
        for (String alias : aliases) {
            assertTrue(alias.matches("[A-Za-z_][A-Za-z0-9_]*"), alias);
            assertTrue(alias.length() <= 30, alias);
            assertEquals(alias, new String(alias.getBytes(StandardCharsets.US_ASCII), StandardCharsets.US_ASCII));
            assertTrue(normalized.add(alias.toLowerCase(Locale.ROOT)), "Duplicate alias: " + alias);
        }
        assertEquals("sel_vente_id", plan.getSelections().get(4).getAlias());
        assertTrue(plan.getSelections().get(5).getAlias().startsWith("sel_vente_id_"),
                plan.getSelections().get(5).getAlias());
    }

    @Test
    void doesNotMutateOriginalVisualizationWhileBuildingAliasedSelections() {
        DashboardVisualization visualization = new DashboardVisualization();
        visualization.setDataSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        visualization.getFields().add(new DashboardField("id", "vente.id", DashboardFieldRole.DIMENSION));
        visualization.getFields().add(new DashboardField("id", "client.id", DashboardFieldRole.DIMENSION));

        DashboardQueryPlan plan = DashboardQueryBuilder.buildSelectionPlan(visualization);

        assertEquals(List.of("vente.id", "client.id"),
                visualization.getFields().stream().map(DashboardField::getColumnName).toList());
        assertEquals(List.of("id", "id"),
                visualization.getFields().stream().map(DashboardField::getKey).toList());
        assertNotEquals(plan.getSelections().get(0).getAlias(), plan.getSelections().get(1).getAlias());
    }

    @Test
    void countStarHasAValidAlias() {
        DashboardQueryPlan plan = DashboardQueryBuilder.buildRowCount(
                new DashboardDataSource("vente", DashboardSourceType.TABLE), "row_count");

        assertEquals(StatisticType.COUNT, plan.getRowStatistic().getStatistic());
        assertTrue(plan.getRowStatistic().targetsRows());
        assertTrue(plan.getRowStatistic().getAlias().matches("[A-Za-z_][A-Za-z0-9_]*"));
        assertTrue(plan.getRowStatistic().getAlias().length() <= 30);
    }

    private static DashboardQueryPlan collisionPlan() {
        return plan(
                selection("id", "vente.id"),
                selection("id", "client.id"),
                aggregate("montant", "vente.montant", StatisticType.SUM),
                aggregate("montant", "vente.montant", StatisticType.AVG));
    }

    private static DashboardQueryPlan plan(DashboardQuerySelection... selections) {
        return plan(List.of(selections));
    }

    private static DashboardQueryPlan plan(List<DashboardQuerySelection> selections) {
        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.setSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        plan.setSelections(new java.util.ArrayList<>(selections));
        return plan;
    }

    private static DashboardQuerySelection selection(String key, String column) {
        DashboardQuerySelection selection = new DashboardQuerySelection();
        selection.setKey(key);
        selection.setColumnName(column);
        return selection;
    }

    private static DashboardQuerySelection aggregate(String key, String column, StatisticType statistic) {
        DashboardQuerySelection selection = selection(key, column);
        selection.setStatisticExpression(new DashboardStatisticExpression(statistic, column, null, false));
        return selection;
    }

    private static List<String> aliases(DashboardQueryPlan plan) {
        return plan.getSelections().stream().map(DashboardQuerySelection::getAlias).toList();
    }
}
