package org.labs.genesis.dashboard.rules;

import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.dashboard.model.*;
import org.labs.genesis.dashboard.query.*;

import java.util.List;
import java.util.Objects;

public final class DashboardMetadataValidator {

    private DashboardMetadataValidator() {
    }

    public static boolean isValid(DashboardVisualization visualization, TableMetadata table) {
        return isValid(visualization, table, table == null ? List.of() : List.of(table));
    }

    public static boolean isValid(
            DashboardVisualization visualization,
            TableMetadata sourceTable,
            List<TableMetadata> availableTables
    ) {
        DashboardQueryPlan selections = selectionsFor(visualization);
        return selections != null && isValid(visualization, sourceTable, availableTables, selections);
    }

    public static boolean isValid(
            DashboardVisualization visualization,
            TableMetadata sourceTable,
            List<TableMetadata> availableTables,
            DashboardQueryPlan selections
    ) {
        if (visualization == null || sourceTable == null || sourceTable.getColumns() == null
                || visualization.getFields() == null || availableTables == null || selections == null) {
            return false;
        }

        try {
            if (visualization.getQueryOptions() != null) {
                DashboardFilterResolver.validateLogicalScopes(visualization.getQueryOptions().getFilters(), selections);
            }
            for (DashboardField field : visualization.getFields()) {
                if (field == null) {
                    return false;
                }
                ColumnMetadata column = findPhysicalColumn(field.getColumnName(), sourceTable, availableTables);
                if (column == null || field.getStatistic() != null
                        && !DashboardStatisticRules.supports(column, field.getStatistic())) {
                    return false;
                }
            }

            if (visualization.getQueryOptions() == null) {
                return true;
            }
            List<DashboardSort> sorts = visualization.getQueryOptions().getSorts();
            if (sorts != null) {
                for (DashboardSort sort : sorts) {
                    if (sort != null && findTargetColumn(
                            sort.getColumnName(), sort.getSelectionAlias(), sort.getSelectionSignature(),
                            selections, sourceTable, availableTables
                    ) == null) {
                        return false;
                    }
                }
            }
            List<DashboardFilterNode> filters = visualization.getQueryOptions().getFilters();
            if (filters != null) {
                for (DashboardFilterNode filter : filters) {
                    if (isInvalidFilterNode(filter, selections, sourceTable, availableTables)) {
                        return false;
                    }
                }
            }
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static DashboardQueryPlan selectionsFor(DashboardVisualization visualization) {
        if (visualization == null || visualization.getFields() == null) {
            return null;
        }
        try {
            DashboardQueryPlan plan = new DashboardQueryPlan();
            for (DashboardField field : visualization.getFields()) {
                if (field == null) {
                    return null;
                }
                plan.getSelections().add(new DashboardQuerySelection(
                        field.getKey(),
                        field.getColumnName(),
                        field.getKey(),
                        field.getRole(),
                        DashboardStatisticResolver.resolve(field)
                ));
            }
            DashboardSelectionAliases.assign(plan);
            return plan;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static boolean isInvalidFilterNode(
            DashboardFilterNode node,
            DashboardQueryPlan selections,
            TableMetadata sourceTable,
            List<TableMetadata> availableTables
    ) {
        if (node instanceof DashboardFilter filter) {
            if (filter.getScope() == null || filter.getScope() == DashboardFilterScope.LEGACY_AUTO) {
                return findTargetColumn(
                        filter.getColumnName(), filter.getSelectionAlias(), filter.getSelectionSignature(),
                        selections, sourceTable, availableTables
                ) == null;
            }
            DashboardFilterResolver.Resolution resolved = DashboardFilterResolver.resolve(selections, filter);
            return findPhysicalColumn(resolved.physicalColumn(), sourceTable, availableTables) == null;
        }
        if (node instanceof DashboardFilterGroup group && group.getChildren() != null) {
            for (DashboardFilterNode child : group.getChildren()) {
                if (isInvalidFilterNode(child, selections, sourceTable, availableTables)) {
                    return true;
                }
            }
            return false;
        }
        return true;
    }

    private static ColumnMetadata findTargetColumn(
            String columnName,
            String selectionAlias,
            String selectionSignature,
            DashboardQueryPlan selections,
            TableMetadata sourceTable,
            List<TableMetadata> availableTables
    ) {
        if (selectionAlias != null && !selectionAlias.isBlank()) {
            DashboardQuerySelection selection = DashboardSelectionResolver.resolveAlias(selections, selectionAlias);
            if (selectionSignature != null && !selectionSignature.isBlank()
                    && !selectionSignature.equals(DashboardSelectionResolver.signature(selection))) {
                throw new IllegalArgumentException("Dashboard selection identity has changed");
            }
            DashboardPhysicalNames.ResolvedColumn requested =
                    DashboardPhysicalNames.findColumn(columnName, sourceTable, availableTables);
            DashboardPhysicalNames.ResolvedColumn selected =
                    DashboardPhysicalNames.findColumn(
                            DashboardSelectionResolver.physicalColumn(selection),
                            sourceTable,
                            availableTables
                    );
            if (requested.table() != selected.table()
                    || !requested.column().getReferencedColumn().equals(selected.column().getReferencedColumn())) {
                throw new IllegalArgumentException("Dashboard selection alias does not match physical column: " + selectionAlias);
            }
            return requested.column();
        }
        DashboardQuerySelection selection = DashboardSelectionResolver.resolve(
                selections, columnName, selectionAlias, selectionSignature
        );
        DashboardPhysicalNames.ResolvedColumn requested = DashboardPhysicalNames.findColumn(
                selection == null ? columnName : DashboardSelectionResolver.physicalColumn(selection),
                sourceTable,
                availableTables
        );
        if (selection == null) {
            long matchingSelections = selections.getSelections().stream()
                    .filter(candidate -> candidate != null)
                    .filter(candidate -> sameColumn(
                            requested,
                            DashboardSelectionResolver.physicalColumn(candidate),
                            sourceTable,
                            availableTables
                    ))
                    .count();
            if (matchingSelections > 1) {
                throw new IllegalArgumentException("Ambiguous dashboard selection: " + columnName);
            }
        }
        return requested.column();
    }

    private static boolean sameColumn(
            DashboardPhysicalNames.ResolvedColumn requested,
            String columnName,
            TableMetadata sourceTable,
            List<TableMetadata> availableTables
    ) {
        if (columnName == null || columnName.isBlank()) {
            return false;
        }
        DashboardPhysicalNames.ResolvedColumn candidate =
                DashboardPhysicalNames.findColumn(columnName, sourceTable, availableTables);
        return requested.table() == candidate.table()
                && Objects.equals(requested.column().getReferencedColumn(), candidate.column().getReferencedColumn());
    }

    private static ColumnMetadata findPhysicalColumn(
            String columnName,
            TableMetadata sourceTable,
            List<TableMetadata> availableTables
    ) {
        if (columnName == null || columnName.isBlank()) {
            return null;
        }
        return DashboardPhysicalNames.findColumn(columnName, sourceTable, availableTables).column();
    }
}
