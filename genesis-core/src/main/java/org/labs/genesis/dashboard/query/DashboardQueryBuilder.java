package org.labs.genesis.dashboard.query;

import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.dashboard.model.*;
import org.labs.genesis.dashboard.model.DashboardEnums.StatisticType;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardSourceType;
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
        if (hasFilters(visualization)) {
            throw new IllegalArgumentException("JDBC metadata is required to normalize dashboard filters");
        }
        return createPlan(visualization);
    }

    private static boolean hasFilters(DashboardVisualization visualization) {
        return visualization.getQueryOptions() != null
                && visualization.getQueryOptions().getFilters() != null
                && visualization.getQueryOptions().getFilters().stream().anyMatch(DashboardQueryBuilder::hasFilter);
    }

    private static boolean hasFilter(DashboardFilterNode node) {
        if (node instanceof DashboardFilter) {
            return true;
        }
        return node instanceof DashboardFilterGroup group
                && group.getChildren() != null
                ? group.getChildren().stream().anyMatch(DashboardQueryBuilder::hasFilter)
                : node != null;
    }

    public static DashboardQueryPlan buildSelectionPlan(
            DashboardVisualization visualization,
            TableMetadata sourceTable,
            List<TableMetadata> availableTables
    ) {
        if (visualization == null || sourceTable == null || availableTables == null) {
            throw new IllegalArgumentException("Dashboard selection metadata is required");
        }
        if (visualization.getFields() == null) {
            throw new IllegalArgumentException("Dashboard selections are required");
        }
        DashboardVisualization normalizedVisualization = new DashboardVisualization();
        normalizedVisualization.setDataSource(new DashboardDataSource(
                sourceTable.getTableName(),
                visualization.getDataSource() == null
                        ? DashboardSourceType.TABLE
                        : visualization.getDataSource().getType()
        ));
        for (DashboardField field : visualization.getFields()) {
            if (field == null) {
                continue;
            }
            DashboardField normalizedField = new DashboardField(
                    field.getKey(),
                    physicalColumn(field.getColumnName(), sourceTable, availableTables),
                    field.getRole()
            );
            normalizedField.setStatistic(field.getStatistic());
            normalizedVisualization.getFields().add(normalizedField);
        }
        return buildSelectionPlan(normalizedVisualization);
    }

    public static DashboardQueryPlan buildSelectionPlan(DashboardVisualization visualization) {
        if (visualization == null) {
            throw new IllegalArgumentException("Dashboard visualization is required");
        }
        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.setSource(visualization.getDataSource());
        if (visualization.getFields() != null) {
            for (DashboardField field : visualization.getFields()) {
                if (field != null) {
                    plan.getSelections().add(createSelection(field));
                }
            }
        }
        DashboardSelectionAliases.assign(plan);
        return plan;
    }

    public static DashboardQueryPlan build(DashboardVisualization visualization, TableMetadata sourceTable, List<TableMetadata> availableTables) {
        validate(visualization);
        DashboardVisualization normalized = normalizeVisualization(visualization, sourceTable, availableTables);
        DashboardQueryPlan plan = createPlan(normalized);
        normalizeSelectionTargets(normalized, plan, sourceTable, availableTables);

        if (normalized.getQueryOptions() != null) {
            DashboardFilterResolver.validateLogicalScopes(normalized.getQueryOptions().getFilters(), plan);
        }

        if (!DashboardMetadataValidator.isValid(normalized, sourceTable, availableTables, plan)) {
            throw new IllegalArgumentException("Invalid dashboard metadata");
        }

        plan.setSourceReference(DashboardPhysicalNames.reference(sourceTable, availableTables));

        if (sourceTable.getDatabase() != null) {
            plan.setDatabaseId(sourceTable.getDatabase().getId());
        }

        normalizeFilterValues(plan, sourceTable, availableTables);

        plan.getJoins().addAll(DashboardJoinResolver.resolve(normalized, sourceTable, availableTables, plan));

        return plan;
    }

    private static DashboardQueryPlan createPlan(DashboardVisualization visualization) {
        DashboardQueryPlan plan = buildSelectionPlan(visualization);
        plan.setOptions(visualization.getQueryOptions());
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

    private static void normalizeSelectionTargets(
            DashboardVisualization visualization,
            DashboardQueryPlan plan,
            TableMetadata sourceTable,
            List<TableMetadata> availableTables
    ) {
        if (visualization.getQueryOptions() == null) {
            return;
        }
        for (DashboardSort sort : visualization.getQueryOptions().getSorts()) {
            if (sort == null) {
                continue;
            }
            normalizeSelectionTarget(sort.getColumnName(), sort.getSelectionAlias(), plan, sourceTable, availableTables,
                    sort.getSelectionSignature(), (column, alias, signature) -> {
                        sort.setColumnName(column);
                        sort.setSelectionAlias(alias);
                        sort.setSelectionSignature(signature);
                    });
        }
        for (DashboardFilterNode node : visualization.getQueryOptions().getFilters()) {
            normalizeSelectionTargets(node, plan, sourceTable, availableTables);
        }
    }

    private static void normalizeSelectionTargets(
            DashboardFilterNode node,
            DashboardQueryPlan plan,
            TableMetadata sourceTable,
            List<TableMetadata> availableTables
    ) {
        if (node instanceof DashboardFilter filter) {
            if (filter.getScope() == DashboardFilterScope.ROW) {
                String physicalColumn = physicalColumn(filter.getColumnName(), sourceTable, availableTables);
                filter.setColumnName(physicalColumn);
                filter.setSelectionAlias(null);
                filter.setSelectionSignature(null);
                return;
            }
            if (filter.getScope() == DashboardFilterScope.AGGREGATE) {
                DashboardFilterResolver.Resolution resolved = DashboardFilterResolver.resolve(plan, filter);
                filter.setColumnName(resolved.physicalColumn());
                filter.setSelectionAlias(resolved.selection().getAlias());
                filter.setSelectionSignature(DashboardSelectionResolver.signature(resolved.selection()));
                return;
            }
            normalizeSelectionTarget(filter.getColumnName(), filter.getSelectionAlias(), plan, sourceTable, availableTables,
                    filter.getSelectionSignature(), (column, alias, signature) -> {
                        filter.setColumnName(column);
                        filter.setSelectionAlias(alias);
                        filter.setSelectionSignature(signature);
                    });
        } else if (node instanceof DashboardFilterGroup group) {
            for (DashboardFilterNode child : group.getChildren()) {
                normalizeSelectionTargets(child, plan, sourceTable, availableTables);
            }
        }
    }

    private static void normalizeSelectionTarget(
            String target,
            String selectionAlias,
            DashboardQueryPlan plan,
            TableMetadata sourceTable,
            List<TableMetadata> availableTables,
            String selectionSignature,
            SelectionTargetUpdater update
    ) {
        DashboardQuerySelection selection = null;
        if (target != null && !target.isBlank() && (selectionAlias == null || selectionAlias.isBlank())) {
            selection = DashboardSelectionResolver.resolve(plan, target, null, selectionSignature);
        }

        String physicalTarget;
        if (selection != null) {
            physicalTarget = DashboardSelectionResolver.physicalColumn(selection);
        } else {
            physicalTarget = physicalColumn(target, sourceTable, availableTables);
        }

        if (selectionAlias != null && !selectionAlias.isBlank()) {
            selection = DashboardSelectionResolver.resolve(plan, physicalTarget, selectionAlias, selectionSignature);
        } else if (selection == null) {
            selection = DashboardSelectionResolver.resolve(plan, physicalTarget, null, selectionSignature);
        }

        if (selection != null) {
            update.accept(DashboardSelectionResolver.physicalColumn(selection), selection.getAlias(),
                    DashboardSelectionResolver.signature(selection));
        } else {
            update.accept(physicalTarget, null, null);
        }
    }

    @FunctionalInterface
    private interface SelectionTargetUpdater {
        void accept(String columnName, String selectionAlias, String selectionSignature);
    }

    private static void normalizeFilterValues(DashboardQueryPlan plan, TableMetadata sourceTable, List<TableMetadata> availableTables) {
        if (plan == null || plan.getOptions() == null || plan.getOptions().getFilters() == null) {
            return;
        }
        for (DashboardFilterNode node : plan.getOptions().getFilters()) {
            normalizeFilterNode(node, plan, sourceTable, availableTables);
        }
    }

    private static void normalizeFilterNode(DashboardFilterNode node, DashboardQueryPlan plan, TableMetadata sourceTable, List<TableMetadata> availableTables) {
        if (node instanceof DashboardFilter filter) {
            normalizeFilterValue(filter, plan, sourceTable, availableTables);
            return;
        }

        if (node instanceof DashboardFilterGroup group && group.getChildren() != null) {
            for (DashboardFilterNode child : group.getChildren()) {
                normalizeFilterNode(child, plan, sourceTable, availableTables);
            }
        }
    }

    private static void normalizeFilterValue(DashboardFilter filter, DashboardQueryPlan plan, TableMetadata sourceTable, List<TableMetadata> availableTables) {
        if (filter == null) {
            return;
        }
        DashboardFilterResolver.Resolution resolved = DashboardFilterResolver.resolve(plan, filter);
        ColumnMetadata column = DashboardPhysicalNames.findColumn(
            resolved.physicalColumn(), sourceTable, availableTables).column();
        normalizeTypedFilter(filter, column, resolved.selection());
    }

    private static void normalizeTypedFilter(
            DashboardFilter filter,
            ColumnMetadata column,
            DashboardQuerySelection selection
    ) {
        StatisticType statistic = null;

        if (selection != null
                && selection.getStatisticExpression() != null) {

            statistic = selection.getStatisticExpression()
                    .getStatistic();
        }

        DashboardFilterValueType type =
                DashboardFilterValueNormalizer.resolveType(
                        column,
                        statistic
                );

        DashboardFilterOperator operator =
                DashboardFilterOperator.parse(
                        filter.getOperator()
                );

        Object normalizedValue;
        try {
            normalizedValue = DashboardFilterValueNormalizer.normalize(
                    type,
                    operator,
                    filter.getValue()
            );
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Invalid dashboard filter for field '" + column.getName()
                            + "' with value '" + String.valueOf(filter.getValue()) + "': "
                            + exception.getMessage(),
                    exception
            );
        }

        filter.setNormalizedType(type);
        filter.setValue(normalizedValue);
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
        DashboardSelectionAliases.assign(plan);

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
                if (sort != null) {
                    result.getQueryOptions().getSorts().add(
                            new DashboardSort(
                                    sort.getColumnName(),
                                    sort.getDirection(),
                                    sort.getSelectionAlias(),
                                    sort.getSelectionSignature()
                            )
                    );
                }
            }

            for (DashboardFilterNode filter : original.getQueryOptions().getFilters()) {
                result.getQueryOptions().getFilters().add(
                        normalizeFilter(filter)
                );
            }
        }

        return result;
    }

    private static DashboardFilterNode normalizeFilter(DashboardFilterNode node) {
        if (node instanceof DashboardFilter filter) {
            return new DashboardFilter(
                    filter.getColumnName(),
                    filter.getOperator(),
                    filter.getValue(),
                    filter.getRelationToPrevious(),
                    filter.getSelectionAlias(),
                    filter.getSelectionSignature(),
                        null,
                        filter.getScope()
            );
        }

        if (node instanceof DashboardFilterGroup group) {
            DashboardFilterGroup result = new DashboardFilterGroup();

            result.setOperator(group.getOperator());

            result.setRelationToPrevious(group.getRelationToPrevious());

            for (DashboardFilterNode child : group.getChildren()) {
                result.addChild(normalizeFilter(child));
            }

            return result;
        }

        throw new IllegalArgumentException("Unsupported dashboard filter");
    }
}