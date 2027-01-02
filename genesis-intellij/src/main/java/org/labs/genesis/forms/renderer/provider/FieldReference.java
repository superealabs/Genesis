package org.labs.genesis.forms.renderer.provider;

import java.util.Objects;
import org.labs.genesis.dashboard.query.DashboardPhysicalNames;

/** A qualified database field selected by a visualization. */
public record FieldReference(
        String datasource,
        String schema,
        String table,
        String column,
        String dataType
) {
    public FieldReference {
        if (table == null || table.isBlank() || column == null || column.isBlank()) {
            throw new IllegalArgumentException("A field must contain a table and column");
        }
    }

    public String qualifiedName() {
        return table + "." + column;
    }

    public static FieldReference parse(String value, String defaultTable) {
        if (value == null || value.isBlank()) {
            return null;
        }

        var parts = DashboardPhysicalNames.parse(value);
        int size = parts.size();
        if (size > 4) {
            throw new IllegalArgumentException("Invalid field reference: " + value);
        }

        if (size == 1) {
            return defaultTable == null || defaultTable.isBlank()
                    ? null
                    : new FieldReference(
                    null,
                    null,
                    defaultTable,
                    parts.getFirst().value(),
                    null
            );
        }

        return new FieldReference(
                size == 4 ? parts.get(0).value() : null,
                size >= 3 ? parts.get(size - 3).value() : null,
                parts.get(size - 2).value(),
                parts.getLast().value(),
                null
        );
    }

    @Override
    public String toString() {
        return qualifiedName();
    }
}
