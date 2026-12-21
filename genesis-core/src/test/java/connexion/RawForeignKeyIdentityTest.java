package connexion;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.labs.genesis.config.langage.Framework;
import org.labs.genesis.config.langage.Language;
import org.labs.genesis.config.langage.generator.sync.models.TableGenerationModel;
import org.labs.genesis.connexion.Database;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.*;
import org.labs.genesis.connexion.model.TableMetadata;
import java.sql.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RawForeignKeyIdentityTest {
    @ParameterizedTest(name = "{0}")
    @CsvSource(value = {"anonymous-null-catalogs|db1|<null>|<null>|<null>",
            "named-null-catalogs|db1|fk_client|<null>|<null>",
            "explicit-catalogs|db1|fk_client|db2|db2",
            "mixed-catalogs|db1|fk_client|db1|<null>",
            "no-connection-catalog|<null>|<null>|<null>|<null>"}, delimiter = '|', nullValues = "<null>")
    void readsRawRowsAndPreservesConnectionCatalogThroughJson(String label, String connectionCatalog,
            String fkName, String fkCatalog, String pkCatalog) throws Exception {
        Connection conn = mock(Connection.class); DatabaseMetaData jdbc = mock(DatabaseMetaData.class);
        Database db = mock(Database.class); Language lang = new Language(); Framework fw = new Framework();
        when(conn.getMetaData()).thenReturn(jdbc); when(conn.getCatalog()).thenReturn(connectionCatalog);
        when(jdbc.getConnection()).thenReturn(conn); when(db.resolveSchema(conn)).thenReturn("sales");
        when(db.fetchColumns(jdbc, "vente", lang, conn, fw)).thenReturn(List.of());
        when(jdbc.getPrimaryKeys(null, "sales", "vente")).thenReturn(mock(ResultSet.class));
        ResultSet rows = mock(ResultSet.class);
        when(jdbc.getImportedKeys(connectionCatalog, "sales", "vente")).thenReturn(rows);
        when(rows.next()).thenReturn(true, false); when(rows.getString("FK_NAME")).thenReturn(fkName);
        when(rows.getString("FKTABLE_CAT")).thenReturn(fkCatalog); when(rows.getString("PKTABLE_CAT")).thenReturn(pkCatalog);
        when(rows.getString("FKTABLE_SCHEM")).thenReturn("sales"); when(rows.getString("PKTABLE_SCHEM")).thenReturn("sales");
        when(rows.getString("FKTABLE_NAME")).thenReturn("vente"); when(rows.getString("PKTABLE_NAME")).thenReturn("client");
        when(rows.getString("FKCOLUMN_NAME")).thenReturn("client_id"); when(rows.getString("PKCOLUMN_NAME")).thenReturn("id");
        when(rows.getInt("KEY_SEQ")).thenReturn(1);
        TableMetadata table = new TableMetadata(); table.setTableName("vente"); table.initialize(conn, null, db, lang, fw);
        var fk = table.getForeignKeys().getFirst();
        assertEquals(fkName, fk.name());
        assertEquals(new TableReference(fkCatalog, "sales", "vente"), fk.foreignTable());
        assertEquals(new TableReference(pkCatalog, "sales", "client"), fk.primaryTable());
        assertEquals(connectionCatalog, table.getConnectionCatalog());
        TableGenerationModel model = new TableGenerationModel(table);
        var mapper = new ObjectMapper();
        TableMetadata restored = mapper.readValue(mapper.writeValueAsString(model), TableGenerationModel.class).generateTableMetadata();
        assertEquals(connectionCatalog, restored.getConnectionCatalog());
        assertEquals(table.getTableReference(), restored.getTableReference());
        assertEquals(table.getForeignKeys(), restored.getForeignKeys());
    }
}
