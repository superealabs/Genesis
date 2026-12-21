package org.labs.genesis.dashboard.query;

import org.labs.genesis.config.Constantes;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.TableReference;

import java.util.ArrayList;
import java.util.List;

public final class DashboardSqlIdentifiers {

    private final int databaseId;

    public DashboardSqlIdentifiers(int databaseId) {
        this.databaseId = databaseId;
    }

    public String quote(String identifier) {
        if (identifier == null || identifier.isEmpty()) {
            throw new IllegalArgumentException("Empty SQL identifier");
        }

        return switch (databaseId) {
            case Constantes.MySQL_ID -> "`" + identifier.replace("`", "``") + "`";
            case Constantes.SQL_Server_ID -> "[" + identifier.replace("]", "]]") + "]";
            default -> "\"" + identifier.replace("\"", "\"\"") + "\"";
        };
    }

    public String column(String table, String column) {
        return quote(table) + "." + quote(column);
    }

    public List<String> tableParts(TableReference reference, String fallbackName) {

        if (reference == null) {
            return List.of(fallbackName);
        }

        List<String> parts = new ArrayList<>();

        if (databaseId == Constantes.MySQL_ID) {
            String namespace = reference.catalog() != null ? reference.catalog() : reference.schema();
            if (namespace != null && !namespace.isEmpty()) {
                parts.add(namespace);
            }

        } else {
            if (databaseId == Constantes.SQL_Server_ID && reference.catalog() != null && reference.schema() != null) {
                parts.add(reference.catalog());
            }

            if (reference.schema() != null && !reference.schema().isEmpty()) {
                parts.add(reference.schema());
            }
        }

        parts.add(reference.name());

        return parts;
    }

    public String table(TableReference reference, String fallbackName) {
        return String.join(
                ".",
                tableParts(reference, fallbackName)
                        .stream()
                        .map(this::quote)
                        .toList()
        );
    }
}