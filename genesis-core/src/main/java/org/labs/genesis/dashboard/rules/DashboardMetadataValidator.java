package org.labs.genesis.dashboard.rules;

import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.dashboard.model.*;
import org.labs.genesis.dashboard.query.DashboardPhysicalNames;

import java.util.Arrays;
import java.util.List;

public final class DashboardMetadataValidator {

    private DashboardMetadataValidator() {
    }

    public static boolean isValid(DashboardVisualization visualization, TableMetadata table) {
        return isValid(visualization, table, table == null ? List.of() : List.of(table));
    }

    public static boolean isValid(DashboardVisualization visualization, TableMetadata sourceTable,
                                  List<TableMetadata> availableTables) {
        if (visualization == null || sourceTable == null || sourceTable.getColumns() == null
                || visualization.getFields() == null) {
            return false;
        }

        for (DashboardField field : visualization.getFields()) {
            if (field == null) return false;
            ColumnMetadata column = findVisualizationColumn(sourceTable, visualization, field.getColumnName(), availableTables);

            if (column == null) {
                return false;
            }

            if (field.getStatistic() != null && !DashboardStatisticRules.supports(column, field.getStatistic())) {
                return false;
            }
        }

        if (visualization.getQueryOptions() != null) {
            List<DashboardSort> sorts = visualization.getQueryOptions().getSorts();
            if (sorts != null) for (DashboardSort sort : sorts)
                if (sort != null && findVisualizationColumn(sourceTable, visualization, sort.getColumnName(), availableTables) == null) return false;
            List<DashboardFilterNode> filters = visualization.getQueryOptions().getFilters();
            if (filters != null) {
                for (DashboardFilterNode filter : filters) {
                    if (isInvalidFilterNode(filter, sourceTable, visualization, availableTables)) {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    private static boolean isInvalidFilterNode(DashboardFilterNode node, TableMetadata sourceTable, DashboardVisualization visualization, List<TableMetadata> availableTables) {
        if (node == null) {
            return true;
        }
        if (node instanceof DashboardFilter filter) {
            return findVisualizationColumn(sourceTable, visualization, filter.getColumnName(), availableTables) == null;
        }

        if (node instanceof DashboardFilterGroup group) {
            if (group.getChildren() == null) {
                return true;
            }
            for (DashboardFilterNode child : group.getChildren()) {
                if (isInvalidFilterNode(child, sourceTable, visualization, availableTables)) {
                    return true;
                }
            }
            return false;
        }
        return true;
    }

    private static ColumnMetadata findVisualizationColumn(TableMetadata sourceTable, DashboardVisualization visualization, String columnName, List<TableMetadata> availableTables) {

        if (columnName == null) {
            return null;
        }

        DashboardField selected = visualization.getFields()
                .stream()
                .filter(field -> field != null && columnName.equals(field.getKey()))
                .findFirst()
                .orElse(null);

        String reference = selected == null ? columnName : selected.getColumnName();

        try {

            return DashboardPhysicalNames.findColumn(
                    reference,
                    sourceTable,
                    availableTables
            ).column();

        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static ColumnMetadata findColumn(TableMetadata table, String columnName) {
        if (columnName == null) {
            return null;
        }

        return Arrays.stream(table.getColumns())
                .filter(column -> column != null)
                .filter(column ->
                        columnName.equalsIgnoreCase(column.getReferencedColumn()) || columnName.equalsIgnoreCase(column.getName()))
                .findFirst()
                .orElse(null);
    }
}
