package connexion;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.labs.genesis.config.langage.Framework;
import org.labs.genesis.config.langage.Language;
import org.labs.genesis.config.langage.generator.sync.models.TableGenerationModel;
import org.labs.genesis.connexion.Database;
import org.labs.genesis.connexion.model.ForeignKeyMetadata;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.*;
import org.labs.genesis.connexion.model.TableMetadata;
import java.sql.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CatalogNormalizationTest {
    @Test
    void tableReferenceAndRowOnlyFillMissingCatalogs() {
        var missing = new TableReference(null, "sales", "vente");
        var explicit = new TableReference("remote", "sales", "client");
        var pair = new ColumnPair(1, "client_id", "id");
        var row = new Row("fk", "pk", missing, explicit, pair);
        assertEquals(new TableReference("local", "sales", "vente"), missing.withDefaultCatalog("local"));
        assertEquals(explicit, explicit.withDefaultCatalog("local"));
        assertEquals(missing, missing.withDefaultCatalog(null));
        assertEquals(new Row("fk", "pk", new TableReference("local", "sales", "vente"), explicit, pair),
                row.withDefaultCatalog("local"));
        assertEquals(row, row.withDefaultCatalog(null));
        assertNotEquals(new TableReference(null, "sales", "client"), explicit);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(value = {"postgres-preserves-jdbc-null-catalogs|genesis_pr323_validation|<null>|<null>|<null>|<null>",
            "explicit-cross-catalog|local|local|remote|local|remote",
            "explicit-source-other|local|remote|remote|remote|remote",
            "both-null|<null>|<null>|<null>|<null>|<null>",
            "mysql|testdb|testdb|testdb|testdb|testdb",
            "oracle|<null>|<null>|<null>|<null>|<null>",
            "sqlserver|testdb|testdb|testdb|testdb|testdb"}, delimiter = '|', nullValues = "<null>")
    void tableInitializationNormalizesOnlyMissingCatalogs(String label, String defaultCatalog,
            String rawForeignCatalog, String rawPrimaryCatalog, String expectedForeign, String expectedPrimary) throws Exception {
        Connection connection = mock(Connection.class);
        DatabaseMetaData jdbc = mock(DatabaseMetaData.class);
        Database database = mock(Database.class);
        Language language = new Language();
        Framework framework = new Framework();
        when(connection.getMetaData()).thenReturn(jdbc);
        when(connection.getCatalog()).thenReturn(defaultCatalog);
        when(jdbc.getConnection()).thenReturn(connection);
        when(database.resolveSchema(connection)).thenReturn("sales");
        when(database.fetchColumns(jdbc, "vente", language, connection, framework)).thenReturn(List.of());
        when(jdbc.getPrimaryKeys(null, "sales", "vente")).thenReturn(mock(ResultSet.class));
        ResultSet rows = mock(ResultSet.class);
        when(jdbc.getImportedKeys(defaultCatalog, "sales", "vente")).thenReturn(rows);
        when(rows.next()).thenReturn(true, false);
        when(rows.getString("FK_NAME")).thenReturn("fk_client");
        when(rows.getString("FKTABLE_CAT")).thenReturn(rawForeignCatalog);
        when(rows.getString("PKTABLE_CAT")).thenReturn(rawPrimaryCatalog);
        when(rows.getString("FKTABLE_SCHEM")).thenReturn("sales");
        when(rows.getString("PKTABLE_SCHEM")).thenReturn("sales");
        when(rows.getString("FKTABLE_NAME")).thenReturn("vente");
        when(rows.getString("PKTABLE_NAME")).thenReturn("client");
        when(rows.getString("FKCOLUMN_NAME")).thenReturn("client_id");
        when(rows.getString("PKCOLUMN_NAME")).thenReturn("id");
        when(rows.getInt("KEY_SEQ")).thenReturn(1);
        TableMetadata table = new TableMetadata();
        table.setTableName("vente");
        table.initialize(connection, null, database, language, framework);
        var key = table.getForeignKeys().getFirst();
        assertEquals(new TableReference(expectedForeign, "sales", "vente"), key.foreignTable());
        assertEquals(new TableReference(expectedPrimary, "sales", "client"), key.primaryTable());
        assertEquals(key.foreignTable(), table.getTableReference());
        var mapper = new ObjectMapper();
        var restored = mapper.readValue(mapper.writeValueAsString(new TableGenerationModel(table)), TableGenerationModel.class).generateTableMetadata();
        assertEquals(table.getTableReference(), restored.getTableReference());
        assertEquals(table.getForeignKeys(), restored.getForeignKeys());
    }
}
