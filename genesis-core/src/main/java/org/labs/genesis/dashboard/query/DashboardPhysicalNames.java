package org.labs.genesis.dashboard.query;

import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.TableReference;
import org.labs.utils.StringUtils;

import java.util.*;
import java.util.function.Function;
import java.util.regex.Pattern;

public final class DashboardPhysicalNames {

    private DashboardPhysicalNames() {
    }

    private static final Pattern IDENTIFIER = Pattern.compile(
            "\\s*(?:\"((?:[^\"]|\"\")*)\""
                    + "|`((?:[^`]|``)*)`"
                    + "|\\[((?:[^\\]]|\\]\\])*)\\]"
                    + "|([\\p{L}\\p{N}_$]+))\\s*(\\.|$)"
    );

    public record Part(
            String value,
            boolean quoted
    ) {
    }

    public record ResolvedColumn(
            TableMetadata table,
            ColumnMetadata column
    ) {

        public String qualifiedName() {
            return token(table.getTableName()) + "." + token(column.getReferencedColumn());
        }
    }

    public static List<Part> parse(String reference) {
        if (reference == null || reference.isBlank()) {
            throw new IllegalArgumentException("Empty SQL identifier");
        }

        String value = reference.trim();

        if (value.regionMatches(true, 0, "COLUMN:", 0, 7)) {
            value = value.substring(7).trim();
        }

        List<Part> parts = new ArrayList<>();
        var matcher = IDENTIFIER.matcher(value);

        int position = 0;

        while (position < value.length()) {

            matcher.region(position, value.length());

            if (!matcher.lookingAt()) {
                throw new IllegalArgumentException("Invalid SQL identifier: " + reference);
            }

            if (matcher.group(1) != null) {
                parts.add(new Part(matcher.group(1).replace("\"\"", "\""), true));
            } else if (matcher.group(2) != null) {
                parts.add(new Part(matcher.group(2).replace("``", "`"), true));
            } else if (matcher.group(3) != null) {
                parts.add(new Part(matcher.group(3).replace("]]", "]"), true));
            } else {
                parts.add(new Part(matcher.group(4), false));
            }

            position = matcher.end();

            if (".".equals(matcher.group(5)) && position == value.length()) {
                throw new IllegalArgumentException("Incomplete SQL identifier: " + reference
                );
            }
        }

        if (parts.isEmpty() || parts.stream().anyMatch(part -> part.value().isEmpty())) {
            throw new IllegalArgumentException("Invalid SQL identifier: " + reference);
        }

        return parts;
    }

    public static String token(String name) {
        if (name.matches("[\\p{L}_][\\p{L}\\p{N}_$]*")) {
            return name;
        }
        return "\"" + name.replace("\"", "\"\"") + "\"";
    }

    private static TableReference rawReference(TableMetadata table) {

        if (table.getTableReference() != null) {
            return table.getTableReference();
        }

        if (table.getForeignKeys() != null) {
            var references = table.getForeignKeys()
                    .stream()
                    .map(foreignKey ->
                            foreignKey.foreignTable()
                    )
                    .filter(ref ->
                            ref.name().equals(table.getTableName())
                    )
                    .distinct()
                    .toList();

            if (references.size() == 1) {
                return references.getFirst();
            }

            if (references.size() > 1) {
                throw new IllegalArgumentException("Ambiguous table identity: " + table.getTableName());
            }
        }

        return new TableReference(table.getConnectionCatalog(), null, table.getTableName());
    }

    public static TableReference reference(TableMetadata table) {
        return rawReference(table).withDefaultCatalog(table.getConnectionCatalog());
    }

    public static TableReference reference(TableMetadata table, List<TableMetadata> availableTables) {

        var scope = DashboardJoinResolver.resolveCatalogScope(table, availableTables);

        TableReference reference = scope.normalize(rawReference(table));

        if (scope.isAmbiguous(reference)) {
            throw new IllegalArgumentException("Ambiguous catalog for table: " + table.getTableName());
        }

        return reference;
    }

    public static TableMetadata findSource(String name, List<TableMetadata> availableTables) {
        return findTable(parse(name), availableTables);
    }

    public static TableMetadata findRelatedTable(List<Part> parts, TableMetadata source, List<TableMetadata> availableTables) {
        var catalogScope = DashboardJoinResolver.resolveCatalogScope(source, availableTables);

        TableReference sourceRef = catalogScope.normalize(rawReference(source));

        if (catalogScope.isAmbiguous(sourceRef)) {
            throw new IllegalArgumentException("Ambiguous catalog for source table: " + source.getTableName());
        }

        List<TableMetadata> candidates =
                availableTables.stream()
                        .filter(Objects::nonNull)
                        .filter(table -> {
                            TableReference ref = catalogScope.normalize(rawReference(table));
                            if (catalogScope.isAmbiguous(ref)) {
                                return false;
                            }

                            return Objects.equals(sourceRef.catalog(), ref.catalog()) && Objects.equals(sourceRef.schema(), ref.schema());
                        })
                        .toList();

        return findTable(parts, candidates, table -> catalogScope.normalize(rawReference(table)));
    }

    private static TableMetadata findTable(List<Part> parts, List<TableMetadata> tables, Function<TableMetadata, TableReference> referenceResolver) {

        if (parts.isEmpty() || parts.size() > 3) {
            throw new IllegalArgumentException("Invalid table reference: " + parts);
        }

        Part tableName = parts.getLast();

        List<TableMetadata> candidates = tables.stream()
                .filter(Objects::nonNull)
                .filter(table -> {

                    TableReference ref = referenceResolver.apply(table);

                    if (parts.size() == 2) {

                        String namespace = ref.schema() != null
                                ? ref.schema()
                                : ref.catalog();

                        return Objects.equals(parts.get(0).value(), namespace);
                    }

                    if (parts.size() == 3) {

                        return Objects.equals(parts.get(0).value(), ref.catalog()) && Objects.equals(parts.get(1).value(), ref.schema());
                    }

                    return true;
                })
                .toList();

        return resolve(
                candidates,
                tableName,
                TableMetadata::getTableName,
                table -> {
                    String camelCase = StringUtils.toCamelCase(table.getTableName().toLowerCase(Locale.ROOT));
                    return table.getClassName() == null ? List.of(camelCase) : List.of(camelCase, table.getClassName());
                }
        );
    }

    private static TableMetadata findTable(List<Part> parts, List<TableMetadata> tables) {
        return findTable(parts, tables, DashboardPhysicalNames::reference);
    }

    public static ResolvedColumn findColumn(String name, TableMetadata source, List<TableMetadata> availableTables) {

        List<Part> parts = parse(name);

        TableMetadata table = parts.size() == 1
                ? source
                : findRelatedTable(
                parts.subList(0, parts.size() - 1),
                source,
                availableTables
        );

        ColumnMetadata column = resolve(
                Arrays.stream(table.getColumns())
                        .filter(Objects::nonNull)
                        .toList(),
                parts.getLast(),
                ColumnMetadata::getReferencedColumn,
                candidate -> candidate.getName() == null
                        ? List.of()
                        : List.of(candidate.getName())
        );

        return new ResolvedColumn(table, column);
    }

    private static <T> T resolve(List<T> candidates, Part target, Function<T, String> physicalName, Function<T, List<String>> javaNames) {

        List<T> matches = candidates.stream()
                .filter(candidate -> target.value().equals(physicalName.apply(candidate)))
                .toList();

        if (matches.isEmpty() && !target.quoted()) {
            matches = candidates.stream()
                    .filter(candidate ->
                            target.value().equalsIgnoreCase(physicalName.apply(candidate)))
                    .toList();
        }

        if (matches.isEmpty() && !target.quoted()) {
            matches = candidates.stream()
                    .filter(candidate -> javaNames.apply(candidate)
                            .stream()
                            .anyMatch(name -> target.value().equalsIgnoreCase(name)))
                    .toList();
        }

        if (matches.size() != 1) {
            throw new IllegalArgumentException("Unknown or ambiguous SQL identifier: " + target.value());
        }

        return matches.get(0);
    }
}