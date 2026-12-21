package connexion;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.labs.genesis.config.langage.Framework;
import org.labs.genesis.config.langage.Language;
import org.labs.genesis.connexion.Database;
import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.TableReference;
import org.labs.genesis.connexion.model.TableMetadata;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JdbcTableReferenceTest {
    @ParameterizedTest(name = "{0}")
    @CsvSource(value = {"PostgreSQL|issue_1|public|<null>|public", "MySQL|testdb|<null>|testdb|<null>",
            "Oracle|<null>|APP|<null>|APP", "SQLServer|testdb|dbo|testdb|dbo", "all-null|<null>|<null>|<null>|<null>"},
            delimiter = '|', nullValues = "<null>")
    void keepsConnectionIdentityWithoutImportedKeysAndJdbcIdentityWithKeys(String label,
            String connectionCatalog, String resolvedSchema, String jdbcCatalog, String jdbcSchema) throws Exception {
        Connection connection = mock(Connection.class);
        DatabaseMetaData metadata = mock(DatabaseMetaData.class);
        Database database = mock(Database.class);
        Language language = new Language();
        Framework framework = new Framework();
        when(connection.getMetaData()).thenReturn(metadata);
        when(connection.getCatalog()).thenReturn(connectionCatalog);
        when(metadata.getConnection()).thenReturn(connection);
        when(database.resolveSchema(connection)).thenReturn(resolvedSchema);
        when(database.fetchColumns(metadata, "client", language, connection, framework)).thenReturn(List.of());
        when(database.fetchColumns(metadata, "vente", language, connection, framework)).thenReturn(List.of());
        ResultSet clientPk = mock(ResultSet.class);
        ResultSet salePk = mock(ResultSet.class);
        when(metadata.getPrimaryKeys(null, resolvedSchema, "client")).thenReturn(clientPk);
        when(metadata.getPrimaryKeys(null, resolvedSchema, "vente")).thenReturn(salePk);
        ResultSet noKeys = mock(ResultSet.class);
        when(metadata.getImportedKeys(connectionCatalog, resolvedSchema, "client")).thenReturn(noKeys);
        ResultSet imported = mock(ResultSet.class);
        when(metadata.getImportedKeys(connectionCatalog, resolvedSchema, "vente")).thenReturn(imported);
        when(imported.next()).thenReturn(true, false);
        when(imported.getString("FK_NAME")).thenReturn("fk_client");
        when(imported.getString("FKTABLE_CAT")).thenReturn(jdbcCatalog);
        when(imported.getString("PKTABLE_CAT")).thenReturn(jdbcCatalog);
        when(imported.getString("FKTABLE_SCHEM")).thenReturn(jdbcSchema);
        when(imported.getString("PKTABLE_SCHEM")).thenReturn(jdbcSchema);
        when(imported.getString("FKTABLE_NAME")).thenReturn("vente");
        when(imported.getString("PKTABLE_NAME")).thenReturn("client");
        when(imported.getString("FKCOLUMN_NAME")).thenReturn("client_id");
        when(imported.getString("PKCOLUMN_NAME")).thenReturn("id");
        when(imported.getInt("KEY_SEQ")).thenReturn(1);
        TableMetadata client = new TableMetadata();
        client.setTableName("client");
        client.initialize(connection, null, database, language, framework);
        TableMetadata sale = new TableMetadata();
        sale.setTableName("vente");
        sale.initialize(connection, null, database, language, framework);
        assertEquals(new TableReference(connectionCatalog, resolvedSchema, "client"), client.getTableReference());
        assertEquals(new TableReference(jdbcCatalog, jdbcSchema, "vente"), sale.getTableReference());
        assertEquals(new TableReference(jdbcCatalog, jdbcSchema, "client"), sale.getForeignKeys().getFirst().primaryTable());
    }
}
