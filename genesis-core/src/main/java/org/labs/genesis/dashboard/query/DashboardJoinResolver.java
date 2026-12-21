package org.labs.genesis.dashboard.query;

import org.labs.genesis.connexion.model.ForeignKeyMetadata;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.dashboard.model.DashboardFilter;
import org.labs.genesis.dashboard.model.DashboardFilterGroup;
import org.labs.genesis.dashboard.model.DashboardFilterNode;
import org.labs.genesis.dashboard.model.DashboardSort;
import org.labs.genesis.dashboard.model.DashboardVisualization;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardJoinType;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.TableReference;

import java.util.*;

public final class DashboardJoinResolver {

    private DashboardJoinResolver() {
    }

    public static List<DashboardJoin> resolve(DashboardVisualization visualization, TableMetadata sourceTable, List<TableMetadata> availableTables) {
        if (visualization == null || sourceTable == null || availableTables == null) {
            return List.of();
        }
        DashboardQueryPlan selections = DashboardQueryBuilder.buildSelectionPlan(visualization);
        return resolve(visualization, sourceTable, availableTables, selections);
    }

    public static List<DashboardJoin> resolve(
            DashboardVisualization visualization,
            TableMetadata sourceTable,
            List<TableMetadata> availableTables,
            DashboardQueryPlan selections
    ) {
        if (visualization == null || sourceTable == null || availableTables == null) {
            return List.of();
        }

        Set<String> requiredTables = collectRequiredTables(visualization, sourceTable, availableTables, selections);

        requiredTables.remove(sourceTable.getTableName());

        if (requiredTables.isEmpty()) {
            return List.of();
        }

        CatalogScope catalogScope = resolveCatalogScope(sourceTable, availableTables);
        List<RelationEdge> edges = buildGraphEdges(availableTables, catalogScope);
        TableReference sourceReference = resolveSourceReference(sourceTable, edges, catalogScope);

        List<DashboardJoin> joins = new ArrayList<>();

        Set<TableReference> alreadyJoined = new HashSet<>();

        alreadyJoined.add(sourceReference);

        for (String target : requiredTables) {

            List<RelationEdge> path = findPath(sourceReference, target, edges);

            for (RelationEdge edge : path) {
                TableReference leftKey = edge.leftTable();
                TableReference rightKey = edge.rightTable();

                if (alreadyJoined.contains(leftKey) && alreadyJoined.contains(rightKey)) {
                    continue;
                }

                TableReference tableToJoin = alreadyJoined.contains(leftKey) ? rightKey : leftKey;

                DashboardJoin join = new DashboardJoin();

                join.setTable(tableToJoin.name());
                join.setTableReference(tableToJoin);

                join.setType(DashboardJoinType.LEFT);

                for (ForeignKeyMetadata.ColumnPair column : edge.columns()) {

                    join.getConditions().add(
                            new DashboardJoinCondition(
                                    leftKey.name(),
                                    column.foreignColumn(),
                                    rightKey.name(),
                                    column.primaryColumn()
                            )
                    );
                }

                joins.add(join);
                alreadyJoined.add(tableToJoin);
            }
        }

        return joins;
    }

    private static Set<String> collectRequiredTables(
            DashboardVisualization visualization,
            TableMetadata sourceTable,
            List<TableMetadata> availableTables,
            DashboardQueryPlan selections
    ) {
        Set<String> tables = new LinkedHashSet<>();
        for (var field : visualization.getFields()) {
            addPhysicalTable(
                    field.getColumnName(),
                    sourceTable,
                    availableTables,
                    tables
            );
        }

        if (visualization.getQueryOptions() != null) {
            for (DashboardSort sort : visualization.getQueryOptions().getSorts()) {
                if (sort == null) {
                    continue;
                }
                String reference = resolveTarget(
                        selections,
                        sort.getColumnName(),
                        sort.getSelectionAlias(),
                        sort.getSelectionSignature()
                );
                addPhysicalTable(reference, sourceTable, availableTables, tables);
            }

            for (DashboardFilterNode filter : visualization.getQueryOptions().getFilters()) {
                collectPhysicalFilterTables(
                        filter,
                        sourceTable,
                        availableTables,
                        selections,
                        tables
                );
            }
        }

        return tables;
    }

    private static void addPhysicalTable(
            String reference,
            TableMetadata source,
            List<TableMetadata> availableTables,
            Set<String> tables
    ) {

        if (reference == null || reference.isBlank()) {
            return;
        }

        List<DashboardPhysicalNames.Part> parts =
                DashboardPhysicalNames.parse(reference);

        TableMetadata table = parts.size() == 1
                ? source
                : DashboardPhysicalNames.findRelatedTable(
                parts.subList(0, parts.size() - 1),
                source,
                availableTables
        );

        tables.add(table.getTableName());
    }

    private static void collectPhysicalFilterTables(
            DashboardFilterNode node,
            TableMetadata source,
            List<TableMetadata> availableTables,
            DashboardQueryPlan selections,
            Set<String> tables
    ) {
        if (node instanceof DashboardFilter filter) {
            String reference = resolveTarget(
                    selections,
                    filter.getColumnName(),
                    filter.getSelectionAlias(),
                    filter.getSelectionSignature()
            );
            addPhysicalTable(reference, source, availableTables, tables);
        } else if (node instanceof DashboardFilterGroup group) {
            for (DashboardFilterNode child : group.getChildren()) {
                collectPhysicalFilterTables(
                        child,
                        source,
                        availableTables,
                        selections,
                        tables
                );
            }
        }
    }

    private static String resolveTarget(
            DashboardQueryPlan selections,
            String columnName,
            String selectionAlias,
            String selectionSignature
    ) {
        if (selections == null) {
            return columnName;
        }
        DashboardQuerySelection selection = DashboardSelectionResolver.resolve(
                selections, columnName, selectionAlias, selectionSignature
        );
        return selection == null ? columnName : DashboardSelectionResolver.physicalColumn(selection);
    }

    private static void collectFilterTables(DashboardFilterNode node, String defaultTable, Set<String> tables
    ) {
        if (node instanceof DashboardFilter filter) {
            addTableFromReference(filter.getColumnName(), defaultTable, tables);
            return;
        }

        if (node instanceof DashboardFilterGroup group) {
            for (DashboardFilterNode child : group.getChildren()) {
                collectFilterTables(child, defaultTable, tables);
            }
        }
    }

    private static void addTableFromReference(String value, String defaultTable, Set<String> tables) {
        if (value == null || value.isBlank()) {
            return;
        }
        String normalized = stripAggregation(value);
        int dot = normalized.indexOf('.');
        if (dot > 0) {
            tables.add(normalized.substring(0, dot));
        } else {
            tables.add(defaultTable);
        }
    }

    private static String stripAggregation(String value) {
        String result = value.trim();
        if (result.matches("(?i)^(SUM|AVG|COUNT|COUNT_DISTINCT|MIN|MAX)\\s*\\(.*\\)$")) {
            int open = result.indexOf('(');
            int close = result.lastIndexOf(')');
            if (open >= 0 && close > open) {
                return result.substring(open + 1, close).trim();
            }
        }

        return result;
    }

    private static List<RelationEdge> buildGraphEdges(List<TableMetadata> tables, CatalogScope catalogScope) {
        List<RelationEdge> edges = new ArrayList<>();
        for (TableMetadata table : tables) {
            if (table == null) {
                continue;
            }
            List<ForeignKeyMetadata> foreignKeys = table.getForeignKeys();

            if (foreignKeys == null) {
                if (Boolean.TRUE.equals(table.getHasFk()) || (table.getColumns() != null && !table.getForeignKeysColumns().isEmpty())) {
                    throw new IllegalStateException("Missing foreign key constraints for table " + table.getTableName() + ". Refresh database metadata.");
                }
                continue;
            }

            List<ForeignKeyMetadata> orderedKeys = new ArrayList<>(foreignKeys);

            orderedKeys.sort(
                    Comparator.comparing(
                            ForeignKeyMetadata::name,
                            Comparator.nullsLast(Comparator.naturalOrder())
                    ).thenComparing(
                            key -> key.columns().toString()
                    )
            );

            for (ForeignKeyMetadata foreignKey : orderedKeys) {
                TableReference foreignTable = catalogScope.normalize(foreignKey.foreignTable());
                TableReference primaryTable = catalogScope.normalize(foreignKey.primaryTable());

                if (!sameNamespace(foreignTable, primaryTable)) {
                    continue;
                }

                if (catalogScope.isAmbiguous(foreignTable) || catalogScope.isAmbiguous(primaryTable)) {
                    continue;
                }

                if (foreignKey.columns().isEmpty()) {
                    continue;
                }

                if (!Objects.equals(foreignTable.schema(), primaryTable.schema()) || !Objects.equals(foreignTable.catalog(), primaryTable.catalog())) {
                    continue;
                }

                edges.add(new RelationEdge(
                        foreignTable,
                        primaryTable,
                        foreignKey.columns()
                ));
            }
        }
        return edges;
    }

    private static List<RelationEdge> findPath(TableReference source, String target, List<RelationEdge> edges) {
        Map<TableReference, List<RelationEdge>> graph = new HashMap<>();

        for (RelationEdge edge : edges) {

            graph.computeIfAbsent(edge.leftTable(), key -> new ArrayList<>()).add(edge);
            graph.computeIfAbsent(edge.rightTable(), key -> new ArrayList<>()).add(edge);
        }

        TableReference targetKey = resolveTargetReference(source, target, graph.keySet());

        Deque<TableReference> queue = new ArrayDeque<>();
        Set<TableReference> visited = new HashSet<>();
        Map<TableReference, TableReference> previousTable = new HashMap<>();
        Map<TableReference, RelationEdge> previousEdge = new HashMap<>();

        queue.add(source);
        visited.add(source);

        while (!queue.isEmpty()) {
            TableReference current = queue.removeFirst();

            if (current.equals(targetKey)) {
                break;
            }

            for (RelationEdge edge : graph.getOrDefault(current, List.of())) {

                TableReference left = edge.leftTable();
                TableReference right = edge.rightTable();

                TableReference next = left.equals(current) ? right : left;

                if (!sameNamespace(source, next)) {
                    continue;
                }

                if (visited.add(next)) {
                    previousTable.put(next, current);
                    previousEdge.put(next, edge);
                    queue.addLast(next);
                }
            }
        }

        if (!visited.contains(targetKey)) {
            throw new IllegalArgumentException("No relationship path found between " + source.name() + " and " + target);
        }
        List<RelationEdge> path = new ArrayList<>();

        TableReference current = targetKey;

        while (!current.equals(source)) {

            RelationEdge edge = previousEdge.get(current);
            path.add(0, edge);
            current = previousTable.get(current);
        }

        return path;
    }

    private static TableReference resolveSourceReference(TableMetadata sourceTable, List<RelationEdge> edges, CatalogScope catalogScope) {

        TableReference reference = sourceTable.getTableReference();

        if (reference != null) {

            reference = catalogScope.normalize(reference);

            if (catalogScope.isAmbiguous(reference)) {
                throw new IllegalArgumentException("Ambiguous catalog for source table: " + sourceTable.getTableName());
            }

            return reference;
        }

        Set<TableReference> candidates = new LinkedHashSet<>();

        if (sourceTable.getForeignKeys() != null) {

            for (ForeignKeyMetadata foreignKey : sourceTable.getForeignKeys()) {
                candidates.add(catalogScope.normalize(foreignKey.foreignTable())
                );
            }

            if (candidates.size() == 1) {
                TableReference candidate = candidates.iterator().next();

                if (catalogScope.isAmbiguous(candidate)) {
                    throw new IllegalArgumentException("Ambiguous catalog for source table: " + sourceTable.getTableName());
                }

                return candidate;
            }

            if (candidates.size() > 1) {
                throw new IllegalArgumentException("Ambiguous source table: " + sourceTable.getTableName());
            }
        }

        if (catalogScope.hasMultipleCatalogs()) {
            throw new IllegalArgumentException("Missing catalog for source table: " + sourceTable.getTableName());
        }

        for (RelationEdge edge : edges) {

            if (edge.leftTable().name().equalsIgnoreCase(sourceTable.getTableName())) {
                candidates.add(edge.leftTable());
            }

            if (edge.rightTable().name().equalsIgnoreCase(sourceTable.getTableName())) {
                candidates.add(edge.rightTable());
            }
        }

        if (candidates.size() == 1) {
            return candidates.iterator().next();
        }

        throw new IllegalArgumentException("Missing or ambiguous source table identity: " + sourceTable.getTableName());
    }

    private static boolean sameNamespace(TableReference first, TableReference second) {
        return Objects.equals(first.catalog(), second.catalog()) && Objects.equals(first.schema(), second.schema());
    }

    private static TableReference resolveTargetReference(TableReference source, String target, Set<TableReference> tables) {

        List<TableReference> candidates = tables.stream()
                .filter(table -> sameNamespace(source, table))
                .filter(table -> table.name().equalsIgnoreCase(target))
                .toList();

        // Priorité au nom physique exact.
        for (TableReference candidate : candidates) {

            if (candidate.name().equals(target)) {
                return candidate;
            }
        }

        if (candidates.size() == 1) {
            return candidates.get(0);
        }

        if (candidates.size() > 1) {
            throw new IllegalArgumentException("Ambiguous target table: " + target);
        }

        throw new IllegalArgumentException("No relationship path found between " + source.name() + " and " + target);
    }

    private static void collectCatalogs(TableMetadata table, Set<String> catalogs) {

        if (table == null) {
            return;
        }

        String connectionCatalog = table.getConnectionCatalog();

        if (connectionCatalog != null) {
            catalogs.add(connectionCatalog);
        }

        TableReference reference = table.getTableReference();

        if (reference != null && reference.catalog() != null) {
            catalogs.add(reference.catalog());
        }

        if (table.getForeignKeys() == null) {
            return;
        }

        for (ForeignKeyMetadata foreignKey : table.getForeignKeys()) {
            String foreignCatalog = foreignKey.foreignTable().catalog();
            String primaryCatalog = foreignKey.primaryTable().catalog();

            if (foreignCatalog != null) {
                catalogs.add(foreignCatalog);
            }

            if (primaryCatalog != null) {
                catalogs.add(primaryCatalog);
            }
        }
    }

    static CatalogScope resolveCatalogScope(TableMetadata sourceTable, List<TableMetadata> availableTables) {

        Set<String> catalogs = new LinkedHashSet<>();
        collectCatalogs(sourceTable, catalogs);
        for (TableMetadata table : availableTables) {
            collectCatalogs(table, catalogs);
        }
        return new CatalogScope(catalogs);
    }

    record CatalogScope(Set<String> knownCatalogs) {

        CatalogScope {
            knownCatalogs = Set.copyOf(knownCatalogs);
        }

        String defaultCatalog() {

            return knownCatalogs.size() == 1
                    ? knownCatalogs.iterator().next()
                    : null;
        }

        boolean hasMultipleCatalogs() {
            return knownCatalogs.size() > 1;
        }

        TableReference normalize(TableReference reference) {
            return reference.withDefaultCatalog(defaultCatalog());
        }

        boolean isAmbiguous(TableReference reference) {
            return hasMultipleCatalogs() && reference.catalog() == null;
        }
    }

    private record RelationEdge(
            TableReference leftTable,
            TableReference rightTable,
            List<ForeignKeyMetadata.ColumnPair> columns
    ) {
    }
}