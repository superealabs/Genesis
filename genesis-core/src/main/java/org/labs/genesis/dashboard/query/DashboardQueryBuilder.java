package org.labs.genesis.dashboard.query;

import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.dashboard.model.*;
import org.labs.genesis.dashboard.rules.DashboardVisualizationRules;
import org.labs.genesis.dashboard.rules.DashboardMetadataValidator;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.dashboard.rules.DashboardStatisticResolver;

import java.util.List;

public final class DashboardQueryBuilder {
    private DashboardQueryBuilder() {
    }

    public static DashboardQueryPlan build(DashboardVisualization visualization) {
        validate(visualization);
        return createPlan(visualization);
    }

    public static DashboardQueryPlan build(DashboardVisualization visualization, TableMetadata sourceTable, List<TableMetadata> availableTables) {
        validate(visualization);
        DashboardVisualization normalized = normalizeVisualization(visualization, sourceTable, availableTables);

        if (!DashboardMetadataValidator.isValid(normalized, sourceTable, availableTables)) {
            throw new IllegalArgumentException("Invalid dashboard metadata");
        }

        DashboardQueryPlan plan = createPlan(normalized);
        plan.setSourceReference(DashboardPhysicalNames.reference(sourceTable, availableTables));

        if (sourceTable.getDatabase() != null) {
            plan.setDatabaseId(sourceTable.getDatabase().getId());
        }

        normalizeFilterValues(plan, sourceTable, availableTables);

        plan.getJoins().addAll(DashboardJoinResolver.resolve(normalized, sourceTable, availableTables));

        return plan;
    }

    private static DashboardQueryPlan createPlan(DashboardVisualization visualization) {
        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.setSource(visualization.getDataSource());
        plan.setOptions(visualization.getQueryOptions());
        for (DashboardField field : visualization.getFields()) {
            plan.getSelections().add(createSelection(field));
        }
        buildGroupBy(plan);

        return plan;
    }

    private static DashboardQuerySelection createSelection(DashboardField field) {
        return new DashboardQuerySelection(
                field.getKey(),
                field.getColumnName(),
                field.getKey(),
                field.getRole(),
                DashboardStatisticResolver.resolve(field)
        );
    }

    private static void buildGroupBy(DashboardQueryPlan plan) {
        boolean hasAggregation =
                plan.getSelections()
                        .stream()
                        .anyMatch(DashboardQuerySelection::isAggregated);

        if (!hasAggregation) {
            return;
        }

        List<String> groupBy = plan.getSelections()
                        .stream()
                        .filter(selection -> !selection.isAggregated())
                        .map(DashboardQuerySelection::getColumnName)
                        .distinct()
                        .toList();

        plan.getGroupBy().addAll(groupBy);
    }

    private static void normalizeFilterValues(DashboardQueryPlan plan, TableMetadata sourceTable, List<TableMetadata> availableTables) {
        if (plan == null || plan.getOptions() == null || plan.getOptions().getFilters() == null) {
            return;
        }
        for (DashboardFilterNode node : plan.getOptions().getFilters()) {
            normalizeFilterNode(node, sourceTable, availableTables);
        }
    }

    private static void normalizeFilterNode(DashboardFilterNode node, TableMetadata sourceTable, List<TableMetadata> availableTables) {
        if (node instanceof DashboardFilter filter) {
            normalizeFilterValue(filter, sourceTable, availableTables);
            return;
        }

        if (node instanceof DashboardFilterGroup group && group.getChildren() != null) {
            for (DashboardFilterNode child : group.getChildren()) {
                normalizeFilterNode(child, sourceTable, availableTables);
            }
        }
    }

    private static void normalizeFilterValue(DashboardFilter filter, TableMetadata sourceTable, List<TableMetadata> availableTables) {
        if (filter == null || filter.getColumnName() == null || filter.getValue() == null) {
            return;
        }
        ColumnMetadata column = findFilterColumn(filter.getColumnName(), sourceTable, availableTables);
        if (column == null) {
            return;
        }
        if (isBooleanColumn(column)) {
            Boolean booleanValue = parseBooleanValue(filter.getValue());
            if (booleanValue != null) {
                filter.setValue(booleanValue);
            }
        }
    }

    private static ColumnMetadata findFilterColumn(String reference, TableMetadata sourceTable, List<TableMetadata> availableTables) {
        try {
            return DashboardPhysicalNames.findColumn(reference, sourceTable, availableTables).column();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static ColumnMetadata findColumn(TableMetadata table, String columnName) {
        if (table == null || table.getColumns() == null) {
            return null;
        }

        for (ColumnMetadata column : table.getColumns()) {
            if (column != null && column.getName() != null && column.getName().equalsIgnoreCase(columnName)) {
                return column;
            }
        }

        return null;
    }

    private static boolean isBooleanColumn(ColumnMetadata column) {
        if (column == null) {
            return false;
        }
        if (column.getType() != null && column.getType().equalsIgnoreCase("Boolean")) {
            return true;
        }
        String columnType = column.getColumnType();
        if (columnType == null) {
            return false;
        }
        String type = columnType.trim().toLowerCase();
        return type.equals("boolean")
                || type.equals("bool")
                || type.equals("bit");
    }

    private static Boolean parseBooleanValue(Object value) {
        if (value instanceof Boolean booleanValue) {
            return booleanValue;
        }
        String text = value.toString().trim().toLowerCase();
        return switch (text) {
            case "true", "1", "yes", "y", "on" -> Boolean.TRUE;
            case "false", "0", "no", "n", "off" -> Boolean.FALSE;
            default -> null;
        };
    }

    private static void validate(DashboardVisualization visualization) {
        if (!DashboardVisualizationRules.isValid(visualization)) {
            throw new IllegalArgumentException("Invalid dashboard visualization");
        }
    }

    public static DashboardQueryPlan build(DashboardVisualization visualization, TableMetadata table) {
        validate(visualization);

        if (!DashboardMetadataValidator.isValid(visualization, table)) {
            throw new IllegalArgumentException("Invalid dashboard metadata");
        }

        return build(visualization, table, List.of(table));
    }

    public static DashboardQueryPlan buildRowCount(DashboardDataSource source, String alias) {
        if (source == null) {
            throw new IllegalArgumentException("Dashboard data source is required");
        }

        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.setSource(source);
        plan.setRowStatistic(DashboardStatisticResolver.countRows(alias));

        return plan;
    }

    private static String physicalColumn(String reference, TableMetadata source, List<TableMetadata> availableTables) {
        return DashboardPhysicalNames.findColumn(reference, source, availableTables).qualifiedName();
    }

    private static DashboardVisualization normalizeVisualization(DashboardVisualization original, TableMetadata source, List<TableMetadata> availableTables) {
        DashboardVisualization result = new DashboardVisualization();

        result.setId(original.getId());
        result.setTitle(original.getTitle());
        result.setType(original.getType());
        result.setLayout(original.getLayout());
        result.setOptions(original.getOptions());

        result.setDataSource(new DashboardDataSource(source.getTableName(), original.getDataSource().getType()));

        for (DashboardField field : original.getFields()) {
            DashboardField normalized = new DashboardField(
                    field.getKey(),
                    physicalColumn(field.getColumnName(), source, availableTables),
                    field.getRole()
            );

            normalized.setStatistic(field.getStatistic());
            result.getFields().add(normalized);
        }

        if (original.getQueryOptions() != null) {
            result.getQueryOptions().setLimit(original.getQueryOptions().getLimit());

            for (DashboardSort sort : original.getQueryOptions().getSorts()) {
                result.getQueryOptions().getSorts().add(
                        new DashboardSort(physicalColumnOrAlias(sort.getColumnName(), original, source, availableTables), sort.getDirection())
                );
            }

            for (DashboardFilterNode filter : original.getQueryOptions().getFilters()) {
                result.getQueryOptions().getFilters().add(
                        normalizeFilter(filter, original, source, availableTables)
                );
            }
        }

        return result;
    }

    private static String physicalColumnOrAlias(String value, DashboardVisualization visualization, TableMetadata source, List<TableMetadata> availableTables) {

        for (DashboardField field : visualization.getFields()) {
            if (value.equals(field.getKey())) {
                return field.getKey();
            }
        }

        return physicalColumn(value, source, availableTables);
    }

    private static DashboardFilterNode normalizeFilter(DashboardFilterNode node, DashboardVisualization visualization, TableMetadata source, List<TableMetadata> availableTables) {
        if (node instanceof DashboardFilter filter) {
            return new DashboardFilter(
                    physicalColumnOrAlias(filter.getColumnName(), visualization, source, availableTables),
                    filter.getOperator(),
                    filter.getValue(),
                    filter.getRelationToPrevious()
            );
        }

        if (node instanceof DashboardFilterGroup group) {
            DashboardFilterGroup result = new DashboardFilterGroup();

            result.setOperator(group.getOperator());

            result.setRelationToPrevious(group.getRelationToPrevious());

            for (DashboardFilterNode child : group.getChildren()) {
                result.addChild(normalizeFilter(child, visualization, source, availableTables));
            }

            return result;
        }

        throw new IllegalArgumentException("Unsupported dashboard filter");
    }
}