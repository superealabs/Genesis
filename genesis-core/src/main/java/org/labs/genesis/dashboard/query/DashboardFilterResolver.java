package org.labs.genesis.dashboard.query;

import org.labs.genesis.dashboard.model.DashboardFilter;
import org.labs.genesis.dashboard.model.DashboardFilterGroup;
import org.labs.genesis.dashboard.model.DashboardFilterNode;
import org.labs.genesis.dashboard.model.DashboardFilterScope;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardLogicalOperator;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public final class DashboardFilterResolver {
    private DashboardFilterResolver() {
    }

    public record Resolution(
            DashboardFilterScope scope,
            DashboardQuerySelection selection,
            String physicalColumn,
            boolean aggregate
    ) {
    }

    public static Resolution resolve(DashboardQueryPlan plan, DashboardFilter filter) {
        if (filter == null) {
            throw new IllegalArgumentException("Dashboard filter is required");
        }
        DashboardFilterScope scope = filter.getScope() == null
                ? DashboardFilterScope.LEGACY_AUTO
                : filter.getScope();
        if (scope == DashboardFilterScope.ROW) {
            return new Resolution(scope, null, filter.getColumnName(), false);
        }

        if (scope == DashboardFilterScope.AGGREGATE) {
            if (filter.getSelectionAlias() == null || filter.getSelectionAlias().isBlank()
                    || filter.getSelectionSignature() == null || filter.getSelectionSignature().isBlank()) {
                throw new IllegalArgumentException("Aggregate filter requires a current selection alias and signature");
            }
            DashboardQuerySelection selection = DashboardSelectionResolver.resolve(
                    plan, filter.getColumnName(), filter.getSelectionAlias(), filter.getSelectionSignature());
            if (selection == null || !selection.isAggregated()) {
                throw new IllegalArgumentException("Aggregate filter must target an aggregated selection");
            }
            return new Resolution(scope, selection, DashboardSelectionResolver.physicalColumn(selection), true);
        }

        DashboardQuerySelection selection = DashboardSelectionResolver.resolve(
                plan, filter.getColumnName(), filter.getSelectionAlias(), filter.getSelectionSignature());
        String physicalColumn = selection == null
                ? filter.getColumnName()
                : DashboardSelectionResolver.physicalColumn(selection);
        return new Resolution(scope, selection, physicalColumn, selection != null && selection.isAggregated());
    }

    public static void validateLogicalScopes(List<DashboardFilterNode> nodes, DashboardQueryPlan plan) {
        validateSequence(nodes, plan, null);
    }

    private static Set<DashboardFilterScope> validateSequence(
            List<DashboardFilterNode> nodes,
            DashboardQueryPlan plan,
            DashboardLogicalOperator forcedOperator
    ) {
        Set<DashboardFilterScope> accumulated = EnumSet.noneOf(DashboardFilterScope.class);
        if (nodes == null) {
            return accumulated;
        }
        for (DashboardFilterNode node : nodes) {
            Set<DashboardFilterScope> current = scopes(node, plan);
            DashboardLogicalOperator relation = forcedOperator == null
                    ? relationToPrevious(node)
                    : forcedOperator;
            if (relation == DashboardLogicalOperator.OR && !accumulated.isEmpty() && !current.isEmpty()) {
                if (accumulated.size() != 1 || current.size() != 1
                        || !accumulated.equals(current)) {
                    throw mixedScopeOr();
                }
            }
            accumulated.addAll(current);
        }
        return accumulated;
    }

    private static Set<DashboardFilterScope> scopes(DashboardFilterNode node, DashboardQueryPlan plan) {
        if (node instanceof DashboardFilter filter) {
            Resolution resolution = resolve(plan, filter);
            return EnumSet.of(resolution.aggregate() ? DashboardFilterScope.AGGREGATE : DashboardFilterScope.ROW);
        }
        if (node instanceof DashboardFilterGroup group) {
            DashboardLogicalOperator forced = group.getOperator() == DashboardLogicalOperator.OR
                    ? DashboardLogicalOperator.OR
                    : DashboardLogicalOperator.AND;
            return validateSequence(group.getChildren(), plan, forced);
        }
        throw new IllegalArgumentException("Unsupported dashboard filter node");
    }

    private static DashboardLogicalOperator relationToPrevious(DashboardFilterNode node) {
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

    private static IllegalArgumentException mixedScopeOr() {
        return new IllegalArgumentException("OR groups cannot mix row and aggregate filters");
    }
}