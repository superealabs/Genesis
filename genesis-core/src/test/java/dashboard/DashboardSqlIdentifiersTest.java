package dashboard;

import org.junit.jupiter.api.Test;
import org.labs.genesis.config.Constantes;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.TableReference;
import org.labs.genesis.dashboard.query.DashboardSqlIdentifiers;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DashboardSqlIdentifiersTest {
    @Test
    void quotesIdentifiersUsingEachSupportedDatabaseDialect() {
        TableReference reference = new TableReference("catalog", "sales", "Order History");

        assertEquals("\"sales\".\"Order History\"",
                new DashboardSqlIdentifiers(Constantes.PostgreSQL_ID).table(reference, "fallback"));
        assertEquals("\"sales\".\"Order History\"",
                new DashboardSqlIdentifiers(Constantes.Oracle_ID).table(reference, "fallback"));
        assertEquals("`catalog`.`Order History`",
                new DashboardSqlIdentifiers(Constantes.MySQL_ID).table(reference, "fallback"));
        assertEquals("[catalog].[sales].[Order History]",
                new DashboardSqlIdentifiers(Constantes.SQL_Server_ID).table(reference, "fallback"));
    }

    @Test
    void escapesDialectSpecificDelimiterCharacters() {
        assertEquals("\"a\"\"b\"", new DashboardSqlIdentifiers(Constantes.PostgreSQL_ID).quote("a\"b"));
        assertEquals("`a``b`", new DashboardSqlIdentifiers(Constantes.MySQL_ID).quote("a`b"));
        assertEquals("[a]]b]", new DashboardSqlIdentifiers(Constantes.SQL_Server_ID).quote("a]b"));
    }
}
