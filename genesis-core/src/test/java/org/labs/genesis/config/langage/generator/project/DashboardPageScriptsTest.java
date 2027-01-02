package org.labs.genesis.config.langage.generator.project;

import org.junit.jupiter.api.Test;
import org.labs.utils.FileUtils;

import static org.junit.jupiter.api.Assertions.*;

class DashboardPageScriptsTest {

    @Test
    void dashboardDependenciesAreEmittedOnceInTheLayoutAndNotInTheDashboardView() throws Exception {
        String scripts = ProjectGenerator.dashboardPageScripts();
        String layout = FileUtils.getFileContent(
                "data_genesis/templates/Template 1/LayoutViewTemplate.templ");
        String dashboard = FileUtils.getFileContent(
                "data_genesis/templates/Template 1/DashboardViewTemplate.templ");

        assertEquals(1, count(scripts, "chart.js@4.4.7"));
        assertEquals(1, count(scripts, "chartjs-plugin-datalabels@2.2.0"));
        assertEquals(1, count(scripts, "leaflet@1.9.4/dist/leaflet.js"));
        assertEquals(1, count(scripts, "th:src=\"@{/js/dashboard.js}\""));
        assertTrue(scripts.indexOf("chart.js@4.4.7")
                < scripts.indexOf("chartjs-plugin-datalabels@2.2.0"));
        assertTrue(scripts.indexOf("chartjs-plugin-datalabels@2.2.0")
                < scripts.indexOf("leaflet@1.9.4/dist/leaflet.js"));
        assertTrue(scripts.indexOf("leaflet@1.9.4/dist/leaflet.js")
                < scripts.indexOf("th:src=\"@{/js/dashboard.js}\""));
        assertEquals(1, count(layout, "${pageScripts}"));
        assertFalse(dashboard.contains("chart.js@"));
        assertFalse(dashboard.contains("chartjs-plugin-datalabels@"));
        assertFalse(dashboard.contains("dashboard.js"));
        assertFalse(dashboard.contains("leaflet@"));
    }

    private int count(String text, String value) {
        return (text.length() - text.replace(value, "").length()) / value.length();
    }
}
