package org.labs.genesis.forms.renderer.provider;

import org.jooq.*;
import org.jooq.Record;
import org.jooq.impl.DSL;
import org.labs.genesis.dashboard.model.*;
import org.labs.genesis.dashboard.model.DashboardEnums.*;
import org.labs.genesis.dashboard.query.*;

import java.sql.Connection;
import java.util.List;

public final class JooqDashboardQueryRenderer implements DashboardQueryRenderer<Select<?>> {
    private final Connection connection;
    private final DSLContext dsl;
    private final FilterConditionBuilder filterBuilder;

    public JooqDashboardQueryRenderer(Connection connection, DSLContext dsl) {
        this.connection = connection;
        this.dsl = dsl;
        this.filterBuilder = new FilterConditionBuilder(connection);
    }

    @Override
    public Select<?> render(DashboardQueryPlan plan) {
        if (plan == null || plan.getSource() == null || plan.getSource().getName() == null) {
            throw new IllegalArgumentException("Dashboard query source is required");
        }
        SelectQuery<Record> query = dsl.selectQuery();
        String sourceName = plan.getSource().getName();
        query.addFrom(physicalTable(plan, sourceName));
        addJoins(query, plan);
        addSelections(query, plan, sourceName);
        addFilters(query, plan, sourceName);
        addGroupBy(query, plan, sourceName);
        addSorts(query, plan, sourceName);
        addLimit(query, plan);
        return query;
    }

    private void addSelections(SelectQuery<Record> query, DashboardQueryPlan plan, String defaultTable
    ) {
        if (plan.getRowStatistic() != null) {
            Field<?> field = renderStatisticSelection(plan.getRowStatistic(), defaultTable);
            query.addSelect(field);
            return;
        }
        for (DashboardQuerySelection selection : plan.getSelections()) {
            Field<?> field = renderSelection(selection, defaultTable);
            if (field != null) {
                query.addSelect(field);
            }
        }
    }

    private Field<?> renderSelection(DashboardQuerySelection selection, String defaultTable) {
        Field<?> field;
        if (selection.getStatisticExpression() != null) {
            field = renderStatistic(selection.getStatisticExpression(), defaultTable);
        } else {
            FieldReference reference = FieldReference.parse(selection.getColumnName(), defaultTable);
            if (reference == null) {
                throw new IllegalArgumentException("Invalid dashboard selection column");
            }
            field = qualified(reference);
        }

        String alias = selection.getAlias();
        if (alias == null || alias.isBlank()) {
            return field;
        }
        return field.as(DSL.name(alias));
    }

    private Field<?> renderStatistic(DashboardStatisticExpression expression, String defaultTable) {

        if (expression == null) {
            return null;
        }

        if (expression.targetsRows()) {
            return DSL.count();
        }

        FieldReference reference = FieldReference.parse(expression.getColumnName(), defaultTable);

        if (reference == null) {
            throw new IllegalArgumentException("Invalid statistic column");
        }

        Field<?> field = qualified(reference);

        return aggregate(expression.getStatistic(), field);
    }

    private Field<?> renderStatisticSelection(DashboardStatisticExpression expression, String defaultTable) {
        Field<?> field = renderStatistic(expression, defaultTable);

        if (field == null) {
            return null;
        }

        String alias = expression.getAlias();

        if (alias != null && !alias.isBlank()) {
            return field.as(alias);
        }

        return field;
    }

    private Field<?> aggregate(StatisticType statistic, Field<?> field) {
        if (statistic == null || statistic == StatisticType.NONE) {
            return field;
        }
        return switch (statistic) {
            case COUNT -> DSL.count(field);
            case COUNT_DISTINCT -> DSL.countDistinct(field);
            case AVG -> DSL.avg(numericField(field));
            case MIN -> DSL.min(field);
            case MAX -> DSL.max(field);
            case SUM -> DSL.sum(numericField(field));
            case NONE -> field;
        };
    }

    @SuppressWarnings("unchecked")
    private Field<? extends Number> numericField(Field<?> field
    ) {
        return (Field<? extends Number>) field;
    }

    private Field<?> qualified(FieldReference reference) {
        return physicalField(reference.table(), reference.column());
    }

    private void addGroupBy(SelectQuery<Record> query, DashboardQueryPlan plan, String defaultTable) {
        for (String column : plan.getGroupBy()) {
            FieldReference reference = FieldReference.parse(column, defaultTable);
            if (reference != null) {
                query.addGroupBy(qualified(reference));
            }
        }
    }

    private void addLimit(SelectQuery<Record> query, DashboardQueryPlan plan) {
        if (plan.getOptions() == null || plan.getOptions().getLimit() == null || plan.getOptions().getLimit() <= 0) {
            return;
        }
        DatabaseType databaseType = databaseType();
        if (databaseType == DatabaseType.SQL_SERVER || databaseType == DatabaseType.ORACLE) {
            return;
        }
        query.addLimit(plan.getOptions().getLimit());
    }

    private void addSorts(SelectQuery<Record> query, DashboardQueryPlan plan, String defaultTable
    ) {
        if (plan.getOptions() == null || plan.getOptions().getSorts() == null) {
            return;
        }
        for (DashboardSort sort : plan.getOptions().getSorts()) {
            if (sort == null || (sort.getColumnName() == null || sort.getColumnName().isBlank())
                    && (sort.getSelectionAlias() == null || sort.getSelectionAlias().isBlank())) {
                continue;
            }
            Field<?> field = findSortField(
                    plan,
                    sort.getColumnName(),
                    sort.getSelectionAlias(),
                    sort.getSelectionSignature(),
                    defaultTable
            );
            if (field == null) {
                continue;
            }
            SortField<?> sortField = sort.getDirection() == DashboardSortDirection.DESC ? field.desc() : field.asc();
            query.addOrderBy(sortField);
        }
    }

    private Field<?> findSortField(
            DashboardQueryPlan plan,
            String column,
            String selectionAlias,
            String selectionSignature,
            String defaultTable
    ) {
        DashboardQuerySelection selection = DashboardSelectionResolver.resolve(
                plan, column, selectionAlias, selectionSignature
        );
        if (selection != null) {
            if (selection.getStatisticExpression() != null) {
                return renderStatistic(selection.getStatisticExpression(), defaultTable);
            }
            FieldReference reference = FieldReference.parse(selection.getColumnName(), defaultTable);
            return reference == null ? null : qualified(reference);
        }

        FieldReference reference = FieldReference.parse(column, defaultTable);
        return reference == null ? null : qualified(reference);
    }

    private void addFilters(SelectQuery<Record> query, DashboardQueryPlan plan, String defaultTable) {
        if (plan.getOptions() == null || plan.getOptions().getFilters() == null || plan.getOptions().getFilters().isEmpty()) {
            return;
        }
        FilterSplit result = splitFilterList(plan.getOptions().getFilters(), plan, defaultTable);
        if (result.where() != null) {
            query.addConditions(result.where());
        }
        if (result.having() != null) {
            query.addHaving(result.having());
        }
    }

    private FilterSplit splitFilterNode(DashboardFilterNode node, DashboardQueryPlan plan, String defaultTable) {
        if (node instanceof DashboardFilter filter) {
            return splitCondition(filter, plan, defaultTable);
        }
        if (node instanceof DashboardFilterGroup group) {
            return splitGroup(group, plan, defaultTable);
        }
        return FilterSplit.empty();
    }

    private Condition renderFilter(DashboardFilter filter, DashboardQueryPlan plan, String defaultTable) {
        ResolvedFilter resolved = resolveFilter(filter, plan, defaultTable);
        return resolved == null ? null : renderFilter(filter, resolved, plan, defaultTable);
    }

    private Condition renderFilter(
            DashboardFilter filter,
            ResolvedFilter resolved,
            DashboardQueryPlan plan,
            String defaultTable
    ) {
        if (filter == null || resolved == null) {
            return null;
        }
        FieldReference reference = resolved.reference();
        String tableName = reference != null ? reference.table() : defaultTable;
        String columnName = reference != null ? reference.column() : filter.getColumnName();
        return filterBuilder.build(resolved.field(), plan.findTableReference(tableName), columnName,
                filter.getOperator(), filter.getValue() == null ? null : filter.getValue().toString());
    }

    private FieldReference resolveFilterReference(DashboardFilter filter, DashboardQueryPlan plan, String defaultTable) {
        ResolvedFilter resolved = resolveFilter(filter, plan, defaultTable);
        return resolved == null ? null : resolved.reference();
    }

    private Field<?> resolveFilterField(DashboardFilter filter, DashboardQueryPlan plan, String defaultTable) {
        ResolvedFilter resolved = resolveFilter(filter, plan, defaultTable);
        return resolved == null ? null : resolved.field();
    }

    private ResolvedFilter resolveFilter(DashboardFilter filter, DashboardQueryPlan plan, String defaultTable) {
        if (filter == null || (filter.getColumnName() == null || filter.getColumnName().isBlank())
                && (filter.getSelectionAlias() == null || filter.getSelectionAlias().isBlank())) {
            return null;
        }
        DashboardQuerySelection selection = DashboardSelectionResolver.resolve(
                plan,
                filter.getColumnName(),
                filter.getSelectionAlias(),
                filter.getSelectionSignature()
        );
        String target = selection == null
                ? filter.getColumnName()
                : DashboardSelectionResolver.physicalColumn(selection);
        FieldReference reference = FieldReference.parse(target, defaultTable);
        if (reference == null) {
            throw new IllegalArgumentException("Invalid dashboard filter column: " + target);
        }
        Field<?> field = selection != null && selection.getStatisticExpression() != null
                ? renderStatistic(selection.getStatisticExpression(), defaultTable)
                : qualified(reference);
        return new ResolvedFilter(selection, reference, field,
                selection != null && selection.isAggregated());
    }

    private FilterSplit splitGroup(DashboardFilterGroup group, DashboardQueryPlan plan, String defaultTable) {
        if (group == null || group.getChildren() == null || group.getChildren().isEmpty()) {
            return FilterSplit.empty();
        }
        return group.getOperator()
                == DashboardLogicalOperator.OR
                ? splitOrGroup(
                group,
                plan,
                defaultTable
        )
                : splitAndGroup(
                group,
                plan,
                defaultTable
        );
    }

    private FilterSplit splitAndGroup(DashboardFilterGroup group, DashboardQueryPlan plan, String defaultTable) {
        Condition where = null;
        Condition having = null;
        for (DashboardFilterNode child : group.getChildren()) {
            FilterSplit split = splitFilterNode(child, plan, defaultTable);
            where = andNullable(where, split.where());
            having = andNullable(having, split.having());
        }
        return new FilterSplit(where, having);
    }

    private FilterSplit splitOrGroup(DashboardFilterGroup group, DashboardQueryPlan plan, String defaultTable) {
        Condition where = null;
        Condition having = null;
        boolean containsWhere = false;
        boolean containsHaving = false;
        for (DashboardFilterNode child : group.getChildren()) {
            FilterSplit split = splitFilterNode(child, plan, defaultTable);
            if (split.isMixed()) {
                throw unsupportedMixedOr();
            }
            if (split.hasWhere()) {
                containsWhere = true;
                where = orNullable(where, split.where());
            }
            if (split.hasHaving()) {
                containsHaving = true;
                having = orNullable(having, split.having());
            }
            if (containsWhere && containsHaving) {
                throw unsupportedMixedOr();
            }
        }
        return new FilterSplit(where, having);
    }

    private IllegalArgumentException unsupportedMixedOr() {
        return new IllegalArgumentException(
                "OR groups cannot mix aggregated and non-aggregated filters"
        );
    }

    private Condition andNullable(Condition current, Condition next) {
        if (next == null) {
            return current;
        }
        if (current == null) {
            return next;
        }
        return current.and(next);
    }

    private Condition orNullable(Condition current, Condition next) {
        if (next == null) {
            return current;
        }
        if (current == null) {
            return next;
        }
        return current.or(next);
    }

    private Condition combineNullable(Condition current, Condition next, DashboardLogicalOperator operator) {
        if (next == null) {
            return current;
        }
        if (current == null) {
            return next;
        }
        return operator == DashboardLogicalOperator.OR ? current.or(next) : current.and(next);
    }

    private boolean isAggregateFilter(DashboardFilter filter, DashboardQueryPlan plan) {
        ResolvedFilter resolved = resolveFilter(filter, plan, plan.getSource().getName());
        return resolved != null && resolved.aggregate();
    }

    private record ResolvedFilter(
            DashboardQuerySelection selection,
            FieldReference reference,
            Field<?> field,
            boolean aggregate
    ) {
    }

    private record FilterSplit(Condition where, Condition having) {
        private static FilterSplit empty() {
            return new FilterSplit(null, null);
        }
        private boolean hasWhere() {
            return where != null;
        }
        private boolean hasHaving() {
            return having != null;
        }
        private boolean isMixed() {
            return hasWhere() && hasHaving();
        }
    }

    private FilterSplit splitFilterList(List<DashboardFilterNode> nodes, DashboardQueryPlan plan, String defaultTable) {
        Condition where = null;
        Condition having = null;
        boolean hasPreviousWhere = false;
        boolean hasPreviousHaving = false;
        for (DashboardFilterNode node : nodes) {
            FilterSplit split = splitFilterNode(node, plan, defaultTable);
            DashboardLogicalOperator relation = relationToPrevious(node);
            if (relation == DashboardLogicalOperator.OR) {
                boolean crossesBoundary = (split.hasWhere() && hasPreviousHaving) || (split.hasHaving() && hasPreviousWhere);
                if (crossesBoundary) {
                    throw unsupportedMixedOr();
                }
            }
            where = combineNullable(where, split.where(), relation);
            having = combineNullable(having, split.having(), relation);
            hasPreviousWhere |= split.hasWhere();
            hasPreviousHaving |= split.hasHaving();
        }
        return new FilterSplit(where, having);
    }

    private DashboardLogicalOperator relationToPrevious(DashboardFilterNode node) {
        if (node instanceof DashboardFilter filter) {
            return filter.getRelationToPrevious() == null
                    ? DashboardLogicalOperator.AND
                    : filter.getRelationToPrevious();
        }
        if (node instanceof DashboardFilterGroup group) {
            return group.getRelationToPrevious() == null
                    ? DashboardLogicalOperator.AND
                    : group.getRelationToPrevious();
        }
        return DashboardLogicalOperator.AND;
    }

    private FilterSplit splitCondition(DashboardFilter filter, DashboardQueryPlan plan, String defaultTable) {
        ResolvedFilter resolved = resolveFilter(filter, plan, defaultTable);
        Condition condition = renderFilter(filter, resolved, plan, defaultTable);
        if (condition == null) {
            return FilterSplit.empty();
        }
        if (resolved.aggregate()) {
            return new FilterSplit(null, condition);
        }
        return new FilterSplit(condition, null);
    }

    private void addJoins(SelectQuery<Record> query, DashboardQueryPlan plan) {
        if (plan.getJoins() == null || plan.getJoins().isEmpty()) {
            return;
        }
        for (DashboardJoin join : plan.getJoins()) {
            if (join == null
                    || join.getTable() == null
                    || join.getConditions() == null
                    || join.getConditions().isEmpty()) {
                continue;
            }
            Table<?> table = physicalTable(plan, join.getTable());
            Condition condition = buildJoinCondition(join);
            if (condition == null) {
                continue;
            }
            query.addJoin(table, toJooqJoinType(join.getType()), condition);
        }
    }

    private Condition buildJoinCondition(DashboardJoin join) {
        Condition result = null;
        for (DashboardJoinCondition condition : join.getConditions()) {
            if (condition == null) {
                continue;
            }
            Field<Object> leftField = physicalField(condition.getLeftTable(), condition.getLeftColumn()).coerce(Object.class);

            Field<Object> rightField = physicalField(condition.getRightTable(), condition.getRightColumn()).coerce(Object.class);

            Condition current = leftField.eq(rightField);
            result = result == null
                            ? current
                            : result.and(current);
        }
        return result;
    }

    private JoinType toJooqJoinType(DashboardJoinType type) {
        if (type == null) {
            return JoinType.LEFT_OUTER_JOIN;
        }
        return switch (type) {
            case INNER ->
                    JoinType.JOIN;

            case LEFT ->
                    JoinType.LEFT_OUTER_JOIN;

            case RIGHT ->
                    JoinType.RIGHT_OUTER_JOIN;

            case FULL ->
                    JoinType.FULL_OUTER_JOIN;
        };
    }

    private enum DatabaseType {
        MYSQL,
        POSTGRESQL,
        MARIADB,
        SQLITE,
        SQL_SERVER,
        ORACLE,
        UNKNOWN
    }

    private DatabaseType databaseType() {
        try {
            String product = connection.getMetaData().getDatabaseProductName().toLowerCase();

            if (product.contains("mysql")) {
                return DatabaseType.MYSQL;
            }

            if (product.contains("mariadb")) {
                return DatabaseType.MARIADB;
            }

            if (product.contains("postgres")) {
                return DatabaseType.POSTGRESQL;
            }

            if (product.contains("sqlite")) {
                return DatabaseType.SQLITE;
            }

            if (product.contains("sql server") || product.contains("microsoft")) {
                return DatabaseType.SQL_SERVER;
            }

            if (product.contains("oracle")) {
                return DatabaseType.ORACLE;
            }

            return DatabaseType.UNKNOWN;

        } catch (Exception e) {
            return DatabaseType.UNKNOWN;
        }
    }

    private Table<?> physicalTable(DashboardQueryPlan plan, String tableName) {
        DashboardSqlIdentifiers identifiers = new DashboardSqlIdentifiers(plan.getDatabaseId());

        var reference = plan.findTableReference(tableName);

        if (databaseType() == DatabaseType.SQL_SERVER) {
            DashboardSqlIdentifiers sqlServerIdentifiers = new DashboardSqlIdentifiers(org.labs.genesis.config.Constantes.SQL_Server_ID);
            return DSL.table(DSL.sql(sqlServerIdentifiers.table(reference, tableName)));
        }

        return DSL.table(DSL.quotedName(identifiers.tableParts(reference, tableName).toArray(String[]::new)));
    }

    private Field<?> physicalField(String tableName, String columnName) {
        if (databaseType() == DatabaseType.SQL_SERVER) {
            DashboardSqlIdentifiers identifiers = new DashboardSqlIdentifiers(org.labs.genesis.config.Constantes.SQL_Server_ID);
            return DSL.field(DSL.sql(identifiers.column(tableName, columnName)));
        }

        return DSL.field(DSL.quotedName(tableName, columnName));
    }
}