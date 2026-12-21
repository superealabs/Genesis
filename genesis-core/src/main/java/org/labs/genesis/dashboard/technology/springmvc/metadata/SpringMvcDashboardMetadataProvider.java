package org.labs.genesis.dashboard.technology.springmvc.metadata;

import org.labs.genesis.dashboard.generation.model.DashboardGenerationModel;
import org.labs.genesis.dashboard.generation.model.DashboardPageGenerationModel;
import org.labs.genesis.dashboard.generation.model.DashboardVisualizationGenerationModel;
import org.labs.genesis.dashboard.model.DashboardField;
import org.labs.genesis.dashboard.model.DashboardLayout;
import org.labs.genesis.dashboard.query.DashboardQueryPlan;
import org.labs.genesis.dashboard.query.DashboardQuerySelection;
import org.labs.genesis.dashboard.technology.springmvc.query.SpringMvcDashboardQueryRenderer;
import org.labs.genesis.dashboard.technology.springmvc.query.SpringMvcRenderedQuery;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.*;
import java.util.*;

public final class SpringMvcDashboardMetadataProvider {

    private SpringMvcDashboardMetadataProvider() {
    }

    public static HashMap<String, Object> getDashboardHashMap(DashboardGenerationModel dashboard) {
        HashMap<String, Object> metadata = new HashMap<>();
        boolean enabled = dashboard != null && dashboard.isEnabled() && !dashboard.isEmpty();

        metadata.put("dashboardEnabled", enabled);
        if (!enabled) {
            metadata.put("dashboardPages", new ArrayList<>());
            metadata.put("dashboardVisualizations", new ArrayList<>());
            metadata.put("dashboardQueries", new ArrayList<>());
            metadata.put("hasDashboardPages", false);
            metadata.put("hasDashboardVisualizations", false);
            return metadata;
        }
        List<Map<String, Object>> pages = new ArrayList<>();
        List<Map<String, Object>> visualizations = new ArrayList<>();
        List<Map<String, Object>> queries = new ArrayList<>();
        int pageIndex = 0;
        for (DashboardPageGenerationModel page : dashboard.getPages()) {
            if (page == null) {
                continue;
            }
            Map<String, Object> pageMetadata = buildPageMetadata(page, visualizations, queries);
            pageMetadata.put("index", pageIndex);
            pageMetadata.put("pageNumber", pageIndex + 1);
            pages.add(pageMetadata);
            pageIndex++;
        }
        metadata.put("dashboardPages", pages);
        metadata.put("dashboardVisualizations", visualizations);
        metadata.put("dashboardQueries", queries);
        metadata.put("dashboardPagesJava", renderPagesJava(pages));
        metadata.put("hasDashboardPages", !pages.isEmpty());
        metadata.put("hasDashboardVisualizations", !visualizations.isEmpty());

        List<String> visualizationIds = visualizations.stream()
                .map(item -> String.valueOf(item.get("id")))
                .toList();
        metadata.put("dashboardVisualizationIdsJava", renderAliases(visualizationIds));

        return metadata;
    }

    private static Map<String, Object> buildPageMetadata(DashboardPageGenerationModel page, List<Map<String, Object>> allVisualizations, List<Map<String, Object>> allQueries) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("id", valueOrEmpty(page.getId()));
        metadata.put("title", valueOrEmpty(page.getTitle()));
        metadata.put("idJava", javaString(page.getId()));
        metadata.put("titleJava", javaString(page.getTitle()));
        metadata.put("idHtmlAttr", DashboardHtmlEscaper.escapeAttribute(page.getId()));
        metadata.put("titleHtmlText", DashboardHtmlEscaper.escapeText(page.getTitle()));
        List<Map<String, Object>> pageVisualizations = new ArrayList<>();
        if (page.getVisualizations() != null) {
            for (DashboardVisualizationGenerationModel visualization : page.getVisualizations()) {
                if (visualization == null) {
                    continue;
                }
                Map<String, Object> visualizationMetadata = buildVisualizationMetadata(page, visualization);
                pageVisualizations.add(visualizationMetadata);
                visualizationMetadata.put("renderIndex", allVisualizations.size());
                allVisualizations.add(visualizationMetadata);
                allQueries.add(buildQueryMetadata(page, visualization)
                );
            }
        }
        metadata.put("visualizations", pageVisualizations);
        metadata.put("hasVisualizations", !pageVisualizations.isEmpty());

        return metadata;
    }

    private static Map<String, Object> buildVisualizationMetadata(DashboardPageGenerationModel page, DashboardVisualizationGenerationModel visualization) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("id", valueOrEmpty(visualization.getId()));
        metadata.put("title", valueOrEmpty(visualization.getTitle()));
        metadata.put("idHtmlAttr", DashboardHtmlEscaper.escapeAttribute(visualization.getId()));
        metadata.put("titleHtmlText", DashboardHtmlEscaper.escapeText(visualization.getTitle()));
        metadata.put("idJava", javaString(visualization.getId()));
        metadata.put("titleJava", javaString(visualization.getTitle()));
        String type = visualization.getType() == null
                        ? ""
                        : visualization.getType().name();
        metadata.put("type", type);
        metadata.put("typeLowerCase", type.toLowerCase(Locale.ROOT));
        metadata.put("pageId", valueOrEmpty(page.getId()));
        metadata.put("pageTitle", valueOrEmpty(page.getTitle()));
        addLayoutMetadata(metadata, visualization.getLayout());
        List<Map<String, Object>> fields = buildFieldsMetadata(visualization.getQueryPlan());
        metadata.put("fields", fields);
        metadata.put("hasFields", !fields.isEmpty());
        if (visualization.getOptions() != null) {
            metadata.put("options", visualization.getOptions());
            metadata.put("legendX", optionString(visualization, "legendX"));
            metadata.put("legendY", optionString(visualization, "legendY"));
            metadata.put("legendTitle", optionString(visualization, "legendTitle"));
            metadata.put("valuePrefix", optionString(visualization, "valuePrefix"));
            metadata.put("valueSuffix", optionString(visualization, "valueSuffix"));
            metadata.put("decimals", optionInteger(visualization, "decimals", 0));
            metadata.put("valuePrefixX", optionString(visualization, "valuePrefixX"));
            metadata.put("valueSuffixX", optionString(visualization, "valueSuffixX"));
            metadata.put("decimalsX", optionInteger(visualization, "decimalsX", 0));
            metadata.put("valuePrefixY", optionString(visualization, "valuePrefixY"));
            metadata.put("valueSuffixY", optionString(visualization, "valueSuffixY"));
            metadata.put("decimalsY", optionInteger(visualization, "decimalsY", 0));
            metadata.put("markerType", optionString(visualization, "markerType").isBlank()? "PIN" :  optionString(visualization, "markerType").toUpperCase(Locale.ROOT));
        } else {
            metadata.put("options", new HashMap<>());
        }

        for (String key : List.of(
                "typeLowerCase",
                "markerType",
                "legendX",
                "legendY",
                "legendTitle",
                "valuePrefix",
                "valueSuffix",
                "valuePrefixX",
                "valueSuffixX",
                "valuePrefixY",
                "valueSuffixY"
        )) {
            addHtmlAttribute(metadata, key);
        }

        return metadata;
    }

    private static String optionString(DashboardVisualizationGenerationModel visualization, String key) {
        if (visualization.getOptions() == null) {
            return "";
        }

        Object value = visualization.getOptions().get(key);
        return value == null ? "" : value.toString();
    }

    private static int optionInteger(DashboardVisualizationGenerationModel visualization, String key, int defaultValue) {
        if (visualization.getOptions() == null) {
            return defaultValue;
        }

        Object value = visualization.getOptions().get(key);

        if (value instanceof Number number) {
            return number.intValue();
        }

        if (value == null) {
            return defaultValue;
        }

        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private static Map<String, Object> buildQueryMetadata(DashboardPageGenerationModel page, DashboardVisualizationGenerationModel visualization) {
        if (visualization.getQueryPlan() == null) {
            throw new IllegalArgumentException(
                    "Dashboard visualization has no query plan: " + visualization.getId()
            );
        }

        SpringMvcRenderedQuery renderedQuery = SpringMvcDashboardQueryRenderer.render(visualization.getQueryPlan());
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("id", valueOrEmpty(visualization.getId()));
        metadata.put("title", valueOrEmpty(visualization.getTitle()));
        metadata.put("pageId", valueOrEmpty(page.getId()));
        metadata.put("type", visualization.getType() == null ? "" : visualization.getType().name());
        metadata.put("idJava", javaString(visualization.getId()));
        metadata.put("sql", renderedQuery.getSql());
        metadata.put("sqlJava", javaString(renderedQuery.getSql()));
        metadata.put("parametersJava", renderParameters(renderedQuery.getParameters()));
        metadata.put("aliasesJava", renderAliases(renderedQuery.getAliases()));
        Integer limit = renderedQuery.getLimit();
        metadata.put("limit", limit);
        metadata.put("hasLimit", limit != null && limit > 0);
        metadata.put("limitJava", limit == null ? "null" : limit.toString());

        return metadata;
    }

    private static List<Map<String, Object>> buildFieldsMetadata(DashboardQueryPlan plan) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (plan == null || plan.getSelections() == null) {
            return result;
        }

        for (DashboardQuerySelection selection : plan.getSelections()) {
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("key", valueOrEmpty(selection.getAlias()));
            metadata.put("logicalKey", valueOrEmpty(selection.getKey()));
            metadata.put("columnName", valueOrEmpty(selection.getColumnName()));
            metadata.put("label", valueOrEmpty(selection.getColumnName()));
            metadata.put("role", selection.getRole() == null ? "" : selection.getRole().name());
            metadata.put("statistic", selection.getStatisticExpression() == null || selection.getStatisticExpression().getStatistic() == null ? "" : selection.getStatisticExpression().getStatistic().name());
            addHtmlAttribute(metadata, "key");
            addHtmlAttribute(metadata, "columnName");
            addHtmlAttribute(metadata, "role");
            addHtmlAttribute(metadata, "logicalKey");
            addHtmlAttribute(metadata, "label");

            result.add(metadata);
        }

        return result;
    }

    private static void addLayoutMetadata(Map<String, Object> metadata, DashboardLayout layout) {
        if (layout == null) {
            metadata.put("layoutX", 0);
            metadata.put("layoutY", 0);
            metadata.put("layoutWidth", 0);
            metadata.put("layoutHeight", 0);

            return;
        }
        metadata.put("layoutX", layout.getX());
        metadata.put("layoutY", layout.getY());
        metadata.put("layoutWidth", layout.getWidth());
        metadata.put("layoutHeight", layout.getHeight());
    }

    private static String renderAliases(List<String> aliases) {
        if (aliases == null || aliases.isEmpty()) {
            return "java.util.Arrays.asList()";
        }
        List<String> values = new ArrayList<>();
        for (String alias : aliases) {
            values.add(javaString(alias));
        }
        return "java.util.Arrays.asList(" + String.join(", ", values) + ")";
    }

    private static String renderParameters(List<Object> parameters) {
        if (parameters == null || parameters.isEmpty()) {
            return "java.util.Arrays.asList()";
        }
        List<String> values = new ArrayList<>();
        for (Object parameter : parameters) {
            values.add(javaLiteral(parameter));
        }
        return "java.util.Arrays.asList(" + String.join(
                ", ", values) + ")";
    }

    private static String javaLiteral(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof String || value instanceof Character) {
            return javaString(value.toString());
        }

        if (value instanceof Boolean || value instanceof Byte || value instanceof Short || value instanceof Integer) {
            return value.toString();
        }

        if (value instanceof Long) {
            return value + "L";
        }

        if (value instanceof Float) {
            return value + "F";
        }

        if (value instanceof Double) {
            return value + "D";
        }

        if (value instanceof BigDecimal decimal) {
            return "new java.math.BigDecimal(" + javaString(decimal.toPlainString()) + ")";
        }

        if (value instanceof BigInteger integer) {
            return "new java.math.BigInteger(" + javaString(integer.toString()) + ")";
        }

        if (value instanceof LocalDate date) {
            return "java.time.LocalDate.parse(" + javaString(date.toString()) + ")";
        }

        if (value instanceof LocalDateTime dateTime) {
            return "java.time.LocalDateTime.parse(" + javaString(dateTime.toString()) + ")";
        }

        if (value instanceof OffsetDateTime dateTime) {
            return "java.time.OffsetDateTime.parse(" + javaString(dateTime.toString()) + ")";
        }

        if (value instanceof Instant instant) {
            return "java.time.Instant.parse(" + javaString(instant.toString()) + ")";
        }

        if (value instanceof LocalTime time) {
            return "java.time.LocalTime.parse(" + javaString(time.toString()) + ")";
        }

        if (value instanceof OffsetTime time) {
            return "java.time.OffsetTime.parse(" + javaString(time.toString()) + ")";
        }

        if (value instanceof UUID uuid) {
            return "java.util.UUID.fromString(" + javaString(uuid.toString()) + ")";
        }

        throw new IllegalArgumentException("Unsupported dashboard SQL parameter type: " + value.getClass().getName());
    }

    private static String javaString(String value) {
        if (value == null) {
            return "null";
        }

        return "\"" + escapeJava(value) + "\"";
    }

    private static String escapeJava(String value) {

        StringBuilder result = new StringBuilder(value.length());

        for (int i = 0; i < value.length(); i++) {

            char c = value.charAt(i);

            switch (c) {

                case '\\' -> result.append("\\\\");
                case '"' -> result.append("\\\"");
                case '\r' -> result.append("\\r");
                case '\n' -> result.append("\\n");
                case '\t' -> result.append("\\t");
                case '\b' -> result.append("\\b");
                case '\f' -> result.append("\\f");

                // Échappements octaux Java empêchant l'interprétation des directives Genesis.
                case '$' -> result.append("\\044");
                case '{' -> result.append("\\173");
                case '}' -> result.append("\\175");

                case '<' -> {
                    if (i + 1 < value.length() && value.charAt(i + 1) == '#') {
                        result.append("\\074");
                    } else {
                        result.append(c);
                    }
                }

                default -> {
                    if (c < 32 || c == 127) {
                        result.append(String.format(Locale.ROOT, "\\%03o", (int) c));
                    } else {
                        result.append(c);
                    }
                }
            }
        }

        return result.toString();
    }

    private static String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String renderPagesJava(List<Map<String, Object>> pages) {
        if (pages == null || pages.isEmpty()) {
            return "java.util.List.of()";
        }

        List<String> renderedPages = new ArrayList<>();
        for (Map<String, Object> page : pages) {
            String id = javaString(String.valueOf(page.get("id")));
            String title = javaString(String.valueOf(page.get("title")));
            renderedPages.add(
                    "java.util.Map.of("
                            + "\"id\", "
                            + id
                            + ", "
                            + "\"title\", "
                            + title
                            + ")"
            );
        }

        return "java.util.List.of(" + String.join(", ", renderedPages) + ")";
    }

    private static void addHtmlAttribute(Map<String, Object> metadata, String key) {
        Object value = metadata.get(key);
        metadata.put(key + "HtmlAttr", DashboardHtmlEscaper.escapeAttribute(value == null ? "" : value.toString()));
    }
}