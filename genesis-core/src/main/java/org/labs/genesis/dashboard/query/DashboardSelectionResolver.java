package org.labs.genesis.dashboard.query;

import org.labs.genesis.dashboard.query.DashboardPhysicalNames.Part;

import java.util.List;
import java.util.Objects;

public final class DashboardSelectionResolver {

    private DashboardSelectionResolver() {
    }

    public static DashboardQuerySelection resolve(
            DashboardQueryPlan plan,
            String columnName,
            String selectionAlias
    ) {
        return resolve(plan, columnName, selectionAlias, null);
    }

    public static DashboardQuerySelection resolve(
            DashboardQueryPlan plan,
            String columnName,
            String selectionAlias,
            String selectionSignature
    ) {
        if (plan == null) {
            throw new IllegalArgumentException("Dashboard query plan is required");
        }

        if (selectionAlias != null && !selectionAlias.isBlank()) {
            DashboardQuerySelection selection = resolveAlias(plan, selectionAlias);
            String physicalColumn = physicalColumn(selection);
            if (columnName == null || !sameReference(columnName, physicalColumn)) {
                throw new IllegalArgumentException(
                        "Dashboard selection alias does not match physical column: " + selectionAlias
                );
            }
            verifySignature(selection, selectionSignature);
            return selection;
        }

        if (columnName == null || columnName.isBlank()) {
            return null;
        }

        List<DashboardQuerySelection> matches = plan.getSelections().stream()
                .filter(Objects::nonNull)
                .filter(selection -> matchesSelection(selection, columnName))
                .toList();
        if (selectionSignature != null && !selectionSignature.isBlank()) {
            matches = matches.stream()
                    .filter(selection -> selectionSignature.equals(signature(selection)))
                    .toList();
        }
        if (matches.size() > 1) {
            throw new IllegalArgumentException("Ambiguous dashboard selection: " + columnName);
        }
        if (matches.isEmpty()) {
            if (selectionSignature != null && !selectionSignature.isBlank()) {
                throw new IllegalArgumentException("Unknown dashboard selection identity");
            }
            return null;
        }
        DashboardQuerySelection selection = matches.getFirst();
        verifySignature(selection, selectionSignature);
        return selection;
    }

    public static DashboardQuerySelection resolveAlias(DashboardQueryPlan plan, String selectionAlias) {
        if (plan == null || selectionAlias == null || selectionAlias.isBlank()) {
            throw new IllegalArgumentException("Dashboard selection alias is required");
        }
        List<DashboardQuerySelection> aliases = plan.getSelections().stream()
                .filter(selection -> selection != null && selectionAlias.equals(selection.getAlias()))
                .toList();
        if (aliases.size() != 1) {
            throw new IllegalArgumentException("Unknown or ambiguous dashboard selection: " + selectionAlias);
        }
        return aliases.getFirst();
    }

    public static String physicalColumn(DashboardQuerySelection selection) {
        if (selection == null) {
            return null;
        }
        DashboardStatisticExpression statistic = selection.getStatisticExpression();
        return statistic == null ? selection.getColumnName() : statistic.getColumnName();
    }

    public static String signature(DashboardQuerySelection selection) {
        if (selection == null) {
            return null;
        }
        DashboardStatisticExpression statistic = selection.getStatisticExpression();
        String statisticName = statistic == null || statistic.getStatistic() == null
                ? ""
                : statistic.getStatistic().name();
        return String.valueOf(selection.getKey()) + "|" + statisticName + "|" + physicalColumn(selection);
    }

    private static void verifySignature(DashboardQuerySelection selection, String signature) {
        if (signature != null && !signature.isBlank() && !signature.equals(signature(selection))) {
            throw new IllegalArgumentException("Dashboard selection identity has changed");
        }
    }

    private static boolean matchesSelection(DashboardQuerySelection selection, String target) {
        return target.equals(selection.getKey())
                || target.equals(selection.getAlias())
                || sameReference(target, selection.getColumnName());
    }

    private static boolean sameReference(String first, String second) {
        if (first == null || second == null) {
            return false;
        }
        try {
            List<Part> firstParts = DashboardPhysicalNames.parse(first);
            List<Part> secondParts = DashboardPhysicalNames.parse(second);
            if (firstParts.size() != secondParts.size()) {
                return false;
            }
            for (int i = 0; i < firstParts.size(); i++) {
                Part left = firstParts.get(i);
                Part right = secondParts.get(i);
                boolean sameValue = left.quoted() && right.quoted()
                        ? left.value().equals(right.value())
                        : !left.quoted() && !right.quoted() && left.value().equalsIgnoreCase(right.value());
                if (!sameValue) {
                    return false;
                }
            }
            return true;
        } catch (IllegalArgumentException ignored) {
            return first.equals(second);
        }
    }
}
