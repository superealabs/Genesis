package connexion;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.labs.genesis.config.langage.Framework;
import org.labs.genesis.config.langage.Language;
import org.labs.genesis.connexion.Database;
import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.*;
import org.labs.genesis.connexion.model.TableMetadata;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TableMetadataForeignKeysTest {
    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3})
    void initializeFetchesWholeConstraintWithJdbcCatalogSchemaAndSequence(int size) throws Exception {
        Connection connection = mock(Connection.class);
        DatabaseMetaData jdbc = mock(DatabaseMetaData.class);
        Database database = mock(Database.class);
        Language language = new Language();
        language.setTypes(Map.of("integer", "Integer"));
        Framework framework = new Framework();
        when(connection.getMetaData()).thenReturn(jdbc);
        when(connection.getCatalog()).thenReturn("issue_1");
        when(jdbc.getConnection()).thenReturn(connection);
        when(database.resolveSchema(connection)).thenReturn("sales");
        ResultSet primaryKeys = mock(ResultSet.class);
        when(jdbc.getPrimaryKeys(null, "sales", "vente")).thenReturn(primaryKeys);
        List<ColumnMetadata> columns = new ArrayList<>();
        for (int i = 1; i <= size; i++) {
            ColumnMetadata column = new ColumnMetadata();
            column.setName("client" + i);
            column.setReferencedColumn("client_" + i);
            column.setType("Integer");
            columns.add(column);
        }
        when(database.fetchColumns(jdbc, "vente", language, connection, framework)).thenReturn(columns);
        ResultSet foreignKeys = mock(ResultSet.class);
        when(jdbc.getImportedKeys("issue_1", "sales", "vente")).thenReturn(foreignKeys);
        AtomicInteger cursor = new AtomicInteger();
        when(foreignKeys.next()).thenAnswer(invocation -> cursor.incrementAndGet() <= size);
        when(foreignKeys.getInt("KEY_SEQ")).thenAnswer(invocation -> size - cursor.get() + 1);
        when(foreignKeys.getString(anyString())).thenAnswer(invocation -> switch ((String) invocation.getArgument(0)) {
            case "FK_NAME" -> "fk_client";
            case "PK_NAME" -> "client_pkey";
            case "FKTABLE_CAT", "PKTABLE_CAT" -> "issue_1";
            case "FKTABLE_SCHEM" -> "sales";
            case "PKTABLE_SCHEM" -> "customers";
            case "FKTABLE_NAME" -> "vente";
            case "PKTABLE_NAME" -> "client";
            case "FKCOLUMN_NAME" -> "client_" + (size - cursor.get() + 1);
            case "PKCOLUMN_NAME" -> "id_" + (size - cursor.get() + 1);
            default -> null;
        });
        for (int i = 1; i <= size; i++) {
            ResultSet referencedColumn = mock(ResultSet.class);
            when(referencedColumn.next()).thenReturn(true, false);
            when(jdbc.getColumns("issue_1", "customers", "client", "id_" + i)).thenReturn(referencedColumn);
            when(database.getDatabaseType(referencedColumn)).thenReturn("integer");
        }
        TableMetadata table = new TableMetadata();
        table.setTableName("vente");
        table.initialize(connection, null, database, language, framework);
        assertEquals(1, table.getForeignKeys().size());
        var key = table.getForeignKeys().getFirst();
        assertEquals(new TableReference("issue_1", "sales", "vente"), key.foreignTable());
        assertEquals(new TableReference("issue_1", "customers", "client"), key.primaryTable());
        assertEquals(size, key.columns().size());
        for (int i = 1; i <= size; i++) {
            assertEquals(new ColumnPair(i, "client_" + i, "id_" + i), key.columns().get(i - 1));
            verify(jdbc).getColumns("issue_1", "customers", "client", "id_" + i);
        }
        assertTrue(table.getHasFk());
        verify(jdbc).getImportedKeys("issue_1", "sales", "vente");
        verify(foreignKeys).close();
        verify(connection, never()).close();
    }
}
