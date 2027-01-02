package dashboard;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.labs.genesis.dashboard.model.DashboardFilterScope;
import org.labs.genesis.forms.ui.visualization.DashboardVisualizationMapper;
import org.labs.genesis.forms.ui.visualization.configuration.editor.GlobalVisualizationOptionsPanel;
import org.labs.genesis.forms.ui.visualization.model.VisualizationConfig;
import org.labs.genesis.forms.ui.visualization.model.VisualizationFilterCondition;
import org.labs.genesis.forms.ui.visualization.model.VisualizationItem;

import java.util.ArrayList;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;

import static org.junit.jupiter.api.Assertions.*;

class VisualizationFilterScopeEditorTest {
    private static final String AGGREGATE_SIGNATURE = "sumAmount|SUM|amende.montant";

    @Test
    void reopeningEditorPreservesLegacyAndAggregateScopeAndIdentity() {
        var panel = new GlobalVisualizationOptionsPanel(List.of(
                new DashboardVisualizationMapper.SelectionTarget(
                        "sumAmount", AGGREGATE_SIGNATURE, "amende.montant", "SUM(amende.montant)", true),
                new DashboardVisualizationMapper.SelectionTarget(
                        "amountColumn", "amountColumn||amende.montant", "amende.montant",
                        "amende.montant", false)));

        VisualizationFilterCondition aggregate = new VisualizationFilterCondition(
                "amende.montant", ">=", "5");
        aggregate.setScope(DashboardFilterScope.AGGREGATE);
        aggregate.setSelectionAlias("sumAmount");
        aggregate.setSelectionSignature(AGGREGATE_SIGNATURE);
        panel.setFilters(List.of(aggregate));

        VisualizationFilterCondition reopened = panel.getFilters().getFirst();
        assertEquals(DashboardFilterScope.AGGREGATE, reopened.getScope());
        assertEquals("sumAmount", reopened.getSelectionAlias());
        assertEquals(AGGREGATE_SIGNATURE, reopened.getSelectionSignature());

        VisualizationFilterCondition legacy = new VisualizationFilterCondition("amende.montant", ">=", "5");
        panel.setFilters(List.of(legacy));
        assertEquals(DashboardFilterScope.LEGACY_AUTO, panel.getFilters().getFirst().getScope());
    }

    @Test
    void aggregateSelectionRefreshesImmediatelyAndPreservesMultipleFilters() throws Exception {
        DashboardVisualizationMapper.SelectionTarget column =
                new DashboardVisualizationMapper.SelectionTarget(
                        "amountColumn", "amountColumn||amende.montant", "amende.montant",
                        "amende.montant", false);
        var panel = new GlobalVisualizationOptionsPanel(List.of(column));

        SwingUtilities.invokeAndWait(() -> {
            panel.refreshSelectionTargets(List.of(
                    new DashboardVisualizationMapper.SelectionTarget(
                            "sumAmount", AGGREGATE_SIGNATURE, "amende.montant",
                            "SUM(amende.montant)", true),
                    column));

            VisualizationFilterCondition sum = aggregateCondition(
                    "sumAmount", AGGREGATE_SIGNATURE, "amende.montant", ">=", "5");
            panel.setFilters(List.of(sum));
        });

        assertTrue(findComboItems(panel).stream().anyMatch(item -> item.contains("SUM(amende.montant)")));
        assertEquals("sumAmount", panel.getFilters().getFirst().getSelectionAlias());

        SwingUtilities.invokeAndWait(() -> {
            String avgSignature = "avgAmount|AVG|amende.montant";
            panel.refreshSelectionTargets(List.of(
                    new DashboardVisualizationMapper.SelectionTarget(
                            "avgAmount", avgSignature, "amende.montant",
                            "AVG(amende.montant)", true),
                    column));

            VisualizationFilterCondition avg = aggregateCondition(
                    "avgAmount", avgSignature, "amende.montant", "<", "20");
            panel.setFilters(List.of(
                    panel.getFilters().getFirst(),
                    avg));
        });

        assertEquals(2, panel.getFilters().size());
        assertTrue(findComboItems(panel).stream().anyMatch(item -> item.contains("AVG(amende.montant)")));
    }

    @Test
    void changingAggregateOrColumnDoesNotSilentlyReplaceIdentity() throws Exception {
        var panel = new GlobalVisualizationOptionsPanel(List.of(
                new DashboardVisualizationMapper.SelectionTarget(
                        "sumAmount", AGGREGATE_SIGNATURE, "amende.montant",
                        "SUM(amende.montant)", true)));

        VisualizationFilterCondition sum = aggregateCondition(
                "sumAmount", AGGREGATE_SIGNATURE, "amende.montant", ">=", "5");
        SwingUtilities.invokeAndWait(() -> panel.setFilters(List.of(sum)));

        SwingUtilities.invokeAndWait(() -> panel.refreshSelectionTargets(List.of(
                new DashboardVisualizationMapper.SelectionTarget(
                        "avgAmount", "avgAmount|AVG|amende.montant", "amende.montant",
                        "AVG(amende.montant)", true))));

        VisualizationFilterCondition afterAggregateChange = panel.getFilters().getFirst();
        assertEquals("sumAmount", afterAggregateChange.getSelectionAlias());
        assertEquals(AGGREGATE_SIGNATURE, afterAggregateChange.getSelectionSignature());
        assertTrue(findComboItems(panel).stream().anyMatch(item -> item.contains("Unavailable selection: sumAmount")));

        SwingUtilities.invokeAndWait(() -> panel.refreshSelectionTargets(List.of(
                new DashboardVisualizationMapper.SelectionTarget(
                        "sumAmount", "sumAmount|SUM|vente.montant", "vente.montant",
                        "SUM(vente.montant)", true))));

        VisualizationFilterCondition afterColumnChange = panel.getFilters().getFirst();
        assertEquals("sumAmount", afterColumnChange.getSelectionAlias());
        assertEquals(AGGREGATE_SIGNATURE, afterColumnChange.getSelectionSignature());
        assertTrue(findComboItems(panel).stream().anyMatch(item -> item.contains("Unavailable selection: sumAmount")));
    }

    private static VisualizationFilterCondition aggregateCondition(
            String alias, String signature, String column, String operator, String value) {
        VisualizationFilterCondition condition = new VisualizationFilterCondition(column, operator, value);
        condition.setScope(DashboardFilterScope.AGGREGATE);
        condition.setSelectionAlias(alias);
        condition.setSelectionSignature(signature);
        return condition;
    }

    private static List<String> findComboItems(JComponent root) {
        List<String> items = new ArrayList<>();
        collectComboItems(root, items);
        return items;
    }

    private static void collectComboItems(java.awt.Container container, List<String> items) {
        for (java.awt.Component component : container.getComponents()) {
            if (component instanceof JComboBox<?> combo) {
                for (int i = 0; i < combo.getItemCount(); i++) {
                    Object item = combo.getItemAt(i);
                    if (item != null) {
                        items.add(item.toString());
                    }
                }
            }
            if (component instanceof java.awt.Container child) {
                collectComboItems(child, items);
            }
        }
    }

    @Test
    void configCopyMapperAndJsonKeepFilterScopeAndSelectionIdentity() throws Exception {
        VisualizationFilterCondition condition = new VisualizationFilterCondition(
                "amende.montant", ">=", "5");
        condition.setScope(DashboardFilterScope.AGGREGATE);
        condition.setSelectionAlias("sumAmount");
        condition.setSelectionSignature(AGGREGATE_SIGNATURE);
        VisualizationConfig config = new VisualizationConfig();
        config.setValue("filters", List.of(condition));

        VisualizationConfig snapshot = config.snapshot();
        VisualizationFilterCondition copied = (VisualizationFilterCondition)
                ((List<?>) snapshot.getValue("filters")).getFirst();
        assertNotSame(condition, copied);
        assertEquals(DashboardFilterScope.AGGREGATE, copied.getScope());
        assertEquals("sumAmount", copied.getSelectionAlias());
        assertEquals(AGGREGATE_SIGNATURE, copied.getSelectionSignature());

        ObjectMapper mapper = new ObjectMapper();
        String json = mapper.writeValueAsString(snapshot.getValue("filters"));
        List<VisualizationFilterCondition> restored = mapper.readValue(json,
                new TypeReference<>() { });
        VisualizationFilterCondition fromJson = restored.getFirst();
        assertEquals(DashboardFilterScope.AGGREGATE, fromJson.getScope());
        assertEquals("sumAmount", fromJson.getSelectionAlias());
        assertEquals(AGGREGATE_SIGNATURE, fromJson.getSelectionSignature());

        var mapped = DashboardVisualizationMapper.map("amende", snapshot,
                new VisualizationItem("KPI", "", "", null, List.of()));
        var coreFilter = (org.labs.genesis.dashboard.model.DashboardFilter)
                mapped.getQueryOptions().getFilters().getFirst();
        assertEquals(DashboardFilterScope.AGGREGATE, coreFilter.getScope());
        assertEquals("sumAmount", coreFilter.getSelectionAlias());
        assertEquals(AGGREGATE_SIGNATURE, coreFilter.getSelectionSignature());
    }
}
