package org.labs.genesis.forms.ui.visualization;

import org.labs.genesis.config.ProjectGenerationContext;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.dashboard.model.*;
import org.labs.genesis.dashboard.model.DashboardEnums.*;
import org.labs.genesis.dashboard.query.DashboardPhysicalNames;
import org.labs.genesis.dashboard.query.DashboardQueryBuilder;
import org.labs.genesis.dashboard.query.DashboardQueryPlan;
import org.labs.genesis.dashboard.query.DashboardQuerySelection;
import org.labs.genesis.dashboard.query.DashboardSelectionResolver;
import org.labs.genesis.forms.ui.visualization.model.*;

import java.util.LinkedHashMap;
import java.util.List;

import java.util.Locale;
import java.util.Map;

/** Maps the dashboard editor's visualization state to its serializable model. */
public final class DashboardVisualizationMapper {
    private DashboardVisualizationMapper() { }

    public record SelectionTarget(String alias, String signature, String columnName, String label, boolean aggregated) {
        public SelectionTarget(String alias, String signature, String columnName, String label) {
            this(alias, signature, columnName, label, false);
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public static List<SelectionTarget> selectionTargets(
            DashboardVisualComponent component,
            ProjectGenerationContext context
    ) {
        if (component == null || context == null || component.getDataSourceName() == null) {
            return List.of();
        }
        DashboardVisualization mapped = map(component, context);
        if (mapped.getFields().isEmpty()) {
            return List.of();
        }

        List<TableMetadata> tables = context.getAllTables();
        TableMetadata source = DashboardPhysicalNames.findSource(mapped.getDataSource().getName(), tables);
        DashboardQueryPlan plan = DashboardQueryBuilder.buildSelectionPlan(mapped, source, tables);
        return plan.getSelections().stream()
                .map(DashboardVisualizationMapper::selectionTarget)
                .toList();
    }

    private static SelectionTarget selectionTarget(DashboardQuerySelection selection) {
        String expression = selection.getColumnName();
        if (selection.getStatisticExpression() != null
                && selection.getStatisticExpression().getStatistic() != null) {
            expression = selection.getStatisticExpression().getStatistic().name()
                    + "(" + selection.getStatisticExpression().getColumnName() + ")";
        }
        return new SelectionTarget(
                selection.getAlias(),
                DashboardSelectionResolver.signature(selection),
                selection.getColumnName(),
            expression + " — " + selection.getKey(),
            selection.isAggregated());
    }

    public static DashboardVisualization map(DashboardVisualComponent component, ProjectGenerationContext context) {
        DashboardVisualization result = new DashboardVisualization();
        result.setId(component.getDashboardId());
        result.setTitle(component.getConfig().getString("title", component.getVisualizationItem().name));
        result.setType(typeFor(component.getVisualizationItem().name));
        String source = component.getDataSourceName();
        DashboardSourceType sourceType = resolveSourceType(source, context);
        result.setDataSource(new DashboardDataSource(source, sourceType));
        mapFields(result, component.getConfig(), component.getVisualizationItem());
        mapVisualOptions(result, component.getConfig(), component.getVisualizationItem());
        if (result.getType() == DashboardVisualizationType.MAP || result.getType() == DashboardVisualizationType.SCATTER) {
            addOptionalMapColumn(result, component.getConfig(), "labelColumn");
        }
        mapQueryOptions(result, component.getConfig());
        return result;
    }

    private static final Map<String, DashboardVisualizationType> KEYWORDS = new LinkedHashMap<>();
    static {
        KEYWORDS.put("DONUT", DashboardVisualizationType.DONUT);
        KEYWORDS.put("PIE", DashboardVisualizationType.PIE);
        KEYWORDS.put("LINE", DashboardVisualizationType.LINE);
        KEYWORDS.put("SCATTER", DashboardVisualizationType.SCATTER);
        KEYWORDS.put("KPI", DashboardVisualizationType.KPI);
        KEYWORDS.put("MAP", DashboardVisualizationType.MAP);
    }

    private static DashboardVisualizationType typeFor(String name) {
        if (name == null || name.isBlank()) {
            return DashboardVisualizationType.TABLE;
        }

        String s = name.toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');

        if (s.contains("BAR")) {
            if (s.contains("HORIZONTAL")) return DashboardVisualizationType.BAR_HORIZONTAL;
            if (s.contains("VERTICAL")) return DashboardVisualizationType.BAR_VERTICAL;
        }

        return KEYWORDS.entrySet().stream()
                .filter(e -> s.contains(e.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(DashboardVisualizationType.TABLE);
    }

    private static DashboardSourceType resolveSourceType(String source, ProjectGenerationContext context) {
        if (source == null || context == null) {
            return DashboardSourceType.TABLE;
        }

        return context.getAllTables()
                .stream()
                .filter(table -> table != null && table.getTableName() != null && matchesSource(table.getTableName(), source))
                .findFirst()
                .map(table -> Boolean.TRUE.equals(table.getIsView()) ? DashboardSourceType.VIEW : DashboardSourceType.TABLE)
                .orElse(DashboardSourceType.TABLE);
    }

    private static boolean matchesSource(String tableName, String sourceName) {
        if (tableName == null || sourceName == null) {
            return false;
        }
        String table = tableName.toLowerCase(Locale.ROOT);
        String source = sourceName.toLowerCase(Locale.ROOT);
        return source.equals(table) || source.endsWith("." + table);
    }

    private static DashboardFilter mapCondition(VisualizationFilterCondition condition) {
        if (condition == null || condition.getColumn() == null || condition.getColumn().isBlank()) {
            return null;
        }
        DashboardLogicalOperator relation = condition.getRelationToPrevious() == FilterLogicalOperator.OR
                        ? DashboardLogicalOperator.OR
                        : DashboardLogicalOperator.AND;
        DashboardFilter filter = new DashboardFilter(
                normalizeColumnReference(condition.getColumn()),
                condition.getOperator(),
                condition.getValue(),
                relation
        );
        filter.setSelectionAlias(condition.getSelectionAlias());
        filter.setSelectionSignature(condition.getSelectionSignature());
        filter.setScope(condition.getScope());
        return filter;
    }

    private static DashboardFilterGroup mapGroup(VisualizationFilterGroup group) {
        if (group == null) {
            return null;
        }
        DashboardFilterGroup result = new DashboardFilterGroup();
        result.setOperator(
                group.getRelation()
                        == FilterLogicalOperator.OR
                        ? DashboardLogicalOperator.OR
                        : DashboardLogicalOperator.AND
        );
        for (VisualizationFilterNode child : group.getChildren()) {
            DashboardFilterNode mapped = mapFilterNode(child);
            if (mapped != null) {
                result.addChild(mapped);
            }
        }
        return result;
    }

    private static DashboardFilterNode mapFilterNode(VisualizationFilterNode node) {
        if (node instanceof VisualizationFilterCondition condition) {
            return mapCondition(condition);}
        if (node instanceof VisualizationFilterGroup group) {
            return mapGroup(group);
        }
        return null;
    }

    private static void mapFilters(DashboardVisualComponent component, DashboardVisualization result) {
        Object filtersValue = component.getConfig().getValue("filters");
        if (!(filtersValue instanceof List<?> filters)) {
            return;
        }
        for (Object item : filters) {
            if (!(item instanceof VisualizationFilterNode node)) {
                continue;
            }
            DashboardFilterNode mapped = mapFilterNode(node);
            if (mapped != null) {
                result.getQueryOptions()
                        .getFilters()
                        .add(mapped);
            }
        }
    }

    public static DashboardVisualization map(String source, VisualizationConfig config, VisualizationItem item) {
        DashboardVisualization result = new DashboardVisualization();
        result.setTitle(config.getString("title", item.name));
        result.setType(typeFor(item.name));
        result.setDataSource(new DashboardDataSource(source, DashboardSourceType.TABLE));
        mapFields(result, config, item);
        mapVisualOptions(result, config, item);
        if (result.getType() == DashboardVisualizationType.MAP || result.getType() == DashboardVisualizationType.SCATTER) {
            addOptionalMapColumn(result, config, "labelColumn");
        }
        mapQueryOptions(result, config);

        return result;
    }

    private static void mapFields(DashboardVisualization result, VisualizationConfig config, VisualizationItem item) {
        for (VisualizationParameter parameter : item.parameters) {
            QueryRole role = parameter.getRole();
            if (role == null
                    || role == QueryRole.FILTER
                    || role == QueryRole.SORT
                    || role == QueryRole.LIMIT) {
                continue;
            }
            Object value = config.getValue(parameter.getKey());
            if (value == null) {
                continue;
            }
            if (role == QueryRole.COLUMNS && value instanceof List<?> values) {
                mapColumns(result, values);
                continue;
            }
            if (value.toString().isBlank()) {
                continue;
            }
            DashboardFieldRole dashboardRole = toDashboardRole(role);
            if (dashboardRole == null) {
                continue;
            }
            DashboardField field = new DashboardField(parameter.getKey(), normalizeColumnReference(value.toString()), dashboardRole);
            if (dashboardRole == DashboardFieldRole.MEASURE) {
                field.setStatistic(resolveStatistic(config, "aggregation"));
            } else if (result.getType() == DashboardVisualizationType.SCATTER && dashboardRole == DashboardFieldRole.VALUE) {
                field.setStatistic(resolveStatistic(config, "xAxis".equals(parameter.getKey()) ? "xAggregation" : "yAggregation"));
            }
            result.getFields().add(field);
        }
    }

    private static void addOptionalMapColumn(DashboardVisualization result, VisualizationConfig config, String key) {
        Object value = config.getValue(key);
        if (value == null || value.toString().isBlank()) {
            return;
        }
        result.getFields().add(new DashboardField(key, normalizeColumnReference(value.toString()), DashboardFieldRole.COLUMN));
    }

    private static void mapColumns(DashboardVisualization result, List<?> values) {
        for (Object value : values) {
            if (value == null || value.toString().isBlank()) {
                continue;
            }
            String column = normalizeColumnReference(value.toString());
            String key = simpleColumnName(column);
            result.getFields().add(new DashboardField(key, column, DashboardFieldRole.COLUMN));
        }
    }

    private static String simpleColumnName(String value
    ) {
        if (value == null) {
            return null;
        }
        String result = value.trim();
        int colon = result.lastIndexOf(':');
        if (colon >= 0) {
            result = result.substring(colon + 1);
        }
        int dot = result.lastIndexOf('.');
        if (dot >= 0) {
            result = result.substring(dot + 1);
        }
        return result;
    }

    private static DashboardFieldRole toDashboardRole(QueryRole role) {
        try {
            String name = role == QueryRole.COLUMNS ? "COLUMN" : role.name();
            return DashboardFieldRole.valueOf(name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static StatisticType resolveStatistic(VisualizationConfig config, String key) {
        String aggregation = config.getString(key, "NONE")
                        .trim()
                        .toUpperCase(Locale.ROOT)
                        .replace(' ', '_');

        try {
            return StatisticType.valueOf(aggregation);

        } catch (IllegalArgumentException e) {
            return StatisticType.NONE;
        }
    }

    private static void mapQueryOptions(DashboardVisualization result, VisualizationConfig config) {
        Object limit = config.getValue("limit");
        if (limit instanceof Number number) {
            result.getQueryOptions().setLimit(number.intValue());
        }
        mapSort(config, result);
        mapFilters(config, result);
    }

    private static void mapSort(VisualizationConfig config, DashboardVisualization result) {
        Object columnValue = config.getValue("sortColumn");
        if (columnValue == null || columnValue.toString().isBlank()) {
            return;
        }
        String directionValue = config.getString("sortDirection", "ASC");
        DashboardSortDirection direction = "DESC".equalsIgnoreCase(directionValue) ? DashboardSortDirection.DESC : DashboardSortDirection.ASC;
        DashboardSort sort = new DashboardSort(normalizeColumnReference(columnValue.toString()), direction);
        sort.setSelectionAlias(config.getString("sortSelectionAlias", null));
        sort.setSelectionSignature(config.getString("sortSelectionSignature", null));
        result.getQueryOptions().getSorts().add(sort);
    }

    private static void mapFilters(VisualizationConfig config, DashboardVisualization result) {
        Object filtersValue = config.getValue("filters");
        if (!(filtersValue instanceof List<?> filters)) {
            return;
        }
        for (Object item : filters) {
            if (!(item instanceof VisualizationFilterNode node)) {
                continue;
            }
            DashboardFilterNode mapped = mapFilterNode(node);
            if (mapped != null) {
                result.getQueryOptions()
                        .getFilters()
                        .add(mapped);
            }
        }
    }

    private static String normalizeColumnReference(String value) {
        if (value == null) {
            return null;
        }

        String result = value.trim();

        if (result.regionMatches(true, 0, "COLUMN:", 0, 7)) {
            return result.substring(7).trim();
        }

        if (result.regionMatches(true, 0, "FORMULA:", 0, 8)) {
            return result.substring(8).trim();
        }

        return result;
    }

    private static void mapVisualOptions(DashboardVisualization result, VisualizationConfig config, VisualizationItem item) {
        if (result == null || config == null || item == null) {
            return;
        }

        for (VisualizationParameter parameter : item.parameters) {
            // Les paramètres qui participent à la requête
            // ne sont pas des options visuelles.
            if (parameter.getRole() != null) {
                continue;
            }

            String key = parameter.getKey();

            if ("title".equals(key)) {
                continue;
            }

            Object value = config.getValue(key);

            if (value == null) {
                continue;
            }

            if (value instanceof String text && text.isBlank()) {
                continue;
            }

            result.getOptions().put(key, value);
        }
    }

}
