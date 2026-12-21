package org.labs.genesis.connexion.model;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

public record ForeignKeyMetadata(
        String name,
        TableReference foreignTable,
        TableReference primaryTable,
        List<ColumnPair> columns
) {

    public ForeignKeyMetadata {
        columns = List.copyOf(columns);
    }

    public record TableReference(
            String catalog,
            String schema,
            String name
    ) {

        public TableReference withDefaultCatalog(String defaultCatalog) {
            if (catalog != null || defaultCatalog == null) {
                return this;
            }

            return new TableReference(defaultCatalog, schema, name);
        }
    }

    public record ColumnPair(
            int keySequence,
            String foreignColumn,
            String primaryColumn
    ) {
    }

    public record Row(
            String name,
            String primaryKeyName,
            TableReference foreignTable,
            TableReference primaryTable,
            ColumnPair column
    ) {

        public static Row from(ResultSet rs) throws SQLException {

            String name = rs.getString("FK_NAME");

            if (name != null && name.isBlank()) {
                name = null;
            }

            return new Row(
                    name,
                    rs.getString("PK_NAME"),

                    new TableReference(
                            rs.getString("FKTABLE_CAT"),
                            rs.getString("FKTABLE_SCHEM"),
                            rs.getString("FKTABLE_NAME")
                    ),

                    new TableReference(
                            rs.getString("PKTABLE_CAT"),
                            rs.getString("PKTABLE_SCHEM"),
                            rs.getString("PKTABLE_NAME")
                    ),

                    new ColumnPair(
                            rs.getInt("KEY_SEQ"),
                            rs.getString("FKCOLUMN_NAME"),
                            rs.getString("PKCOLUMN_NAME")
                    )
            );
        }

        public Row withDefaultCatalog(String defaultCatalog) {
            return new Row(
                    name,
                    primaryKeyName,
                    foreignTable.withDefaultCatalog(defaultCatalog),
                    primaryTable.withDefaultCatalog(defaultCatalog),
                    column
            );
        }
    }

    private record ConstraintKey(
            String name,
            String primaryKeyName,
            TableReference foreignTable,
            TableReference primaryTable
    ) {
    }

    public static List<ForeignKeyMetadata> group(List<Row> rows) throws SQLException {

        Map<ConstraintKey, List<ColumnPair>> groups = new LinkedHashMap<>();

        for (Row row : rows) {

            ConstraintKey key = new ConstraintKey(
                    row.name(),
                    row.name() == null
                            ? row.primaryKeyName()
                            : null,
                    row.foreignTable(),
                    row.primaryTable()
            );

            groups.computeIfAbsent(
                    key,
                    ignored -> new ArrayList<>()
            ).add(row.column());
        }

        List<ForeignKeyMetadata> result = new ArrayList<>();

        for (var entry : groups.entrySet()) {

            ConstraintKey key = entry.getKey();
            List<ColumnPair> columns = entry.getValue();

            columns.sort(
                    Comparator.comparingInt(ColumnPair::keySequence)
            );

            // Plusieurs FK simples non nommées.
            if (key.name() == null && columns.stream().allMatch(column -> column.keySequence() == 1)) {

                for (ColumnPair column : columns) {

                    result.add(new ForeignKeyMetadata(
                            null,
                            key.foreignTable(),
                            key.primaryTable(),
                            List.of(column)
                    ));
                }

                continue;
            }

            // Vérifier que KEY_SEQ forme une séquence complète, sans doublons.
            for (int i = 0; i < columns.size(); i++) {

                if (columns.get(i).keySequence() != i + 1) {

                    throw new SQLException("Ambiguous or invalid foreign key " + "metadata: " + key);
                }
            }

            result.add(new ForeignKeyMetadata(
                    key.name(),
                    key.foreignTable(),
                    key.primaryTable(),
                    columns
            ));
        }

        return result;
    }
}