package org.labs.genesis.dashboard.query;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class DashboardSelectionAliases {

    private static final int MAX_LENGTH = 30;

    private DashboardSelectionAliases() {
    }

    public static void assign(DashboardQueryPlan plan) {
        List<DashboardQuerySelection> selections = plan.getSelections();

        Map<String, Integer> occurrences = new HashMap<>();
        Set<String> reserved = new HashSet<>();
        Set<String> used = new HashSet<>();

        // Réserver toutes les clés existantes valides.
        for (DashboardQuerySelection selection : selections) {
            String key = selection.getKey();

            if (isValid(key)) {
                String normalized = canonical(key);

                occurrences.merge(normalized, 1, Integer::sum);
                reserved.add(normalized);
            }
        }

        for (DashboardQuerySelection selection : selections) {

            String key = selection.getKey();
            String alias;

            if (isValid(key) && occurrences.getOrDefault(canonical(key), 0) == 1) {
                alias = key;
            } else {
                String base = buildBase(selection);
                alias = allocate(base, reserved, used);
            }

            applyAlias(selection, alias);

            used.add(canonical(alias));
        }

        if (plan.getRowStatistic() != null) {
            DashboardStatisticExpression statistic = plan.getRowStatistic();
            String alias = statistic.getAlias();
            if (!isValid(alias)) {
                alias = allocate("value", reserved, used);
            }

            statistic.setAlias(alias);
        }
    }

    private static String buildBase(DashboardQuerySelection selection) {
        String column = selection.getColumnName();

        StringBuilder base = new StringBuilder("sel_");

        base.append(column == null || column.isBlank() ? "value" : column);

        if (selection.getStatisticExpression() != null && selection.getStatisticExpression().getStatistic() != null) {
            base.append("_").append(
                    selection.getStatisticExpression().getStatistic().name()
            );
        }

        return base.toString()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9_]", "_")
                .replaceAll("_+", "_");
    }

    private static String allocate(String base, Set<String> reserved, Set<String> used) {
        int index = 1;

        while (true) {

            String suffix = index == 1
                    ? ""
                    : "_" + index;

            int availableLength =
                    MAX_LENGTH - suffix.length();

            String prefix = base.substring(
                    0,
                    Math.min(base.length(), availableLength)
            );

            String candidate = prefix + suffix;
            String normalized = canonical(candidate);

            if (!reserved.contains(normalized) && !used.contains(normalized)) {
                return candidate;
            }

            index++;
        }
    }

    private static boolean isValid(String alias) {
        return alias != null
                && alias.length() <= MAX_LENGTH
                && alias.matches("[A-Za-z_][A-Za-z0-9_]*");
    }

    private static String canonical(String alias) {
        return alias.toLowerCase(Locale.ROOT);
    }

    private static void applyAlias(DashboardQuerySelection selection, String alias) {
        selection.setAlias(alias);
        if (selection.getStatisticExpression() != null) {
            selection.getStatisticExpression().setAlias(alias);
        }
    }
}