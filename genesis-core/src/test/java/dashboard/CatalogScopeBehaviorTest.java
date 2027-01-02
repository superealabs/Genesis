package dashboard;

import org.junit.jupiter.api.Test;
import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.connexion.model.ForeignKeyMetadata;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.*;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.dashboard.model.*;
import org.labs.genesis.dashboard.query.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.labs.genesis.dashboard.model.DashboardEnums.*;

class CatalogScopeBehaviorTest {
    private static TableReference ref(String cat, String schema, String name) { return new TableReference(cat, schema, name); }
    private static ForeignKeyMetadata key(String name, TableReference from, TableReference to) {
        return new ForeignKeyMetadata(name, from, to, List.of(new ColumnPair(1, "client_id", "id"), new ColumnPair(2, "site", "site")));
    }
    private static TableMetadata table(TableReference ref, String connectionCatalog, ForeignKeyMetadata... keys) {
        TableMetadata t = new TableMetadata();
        t.setTableName(ref.name()); t.setTableReference(ref); t.setConnectionCatalog(connectionCatalog);
        t.setColumns(new ColumnMetadata[0]); t.setForeignKeys(List.of(keys)); t.setHasFk(keys.length > 0);
        return t;
    }
    private static List<DashboardJoin> resolve(TableMetadata source, String target, TableMetadata... tables) {
        DashboardVisualization v = new DashboardVisualization();
        v.getFields().add(new DashboardField("target", target + ".id", DashboardFieldRole.DIMENSION));
        return DashboardJoinResolver.resolve(v, source, List.of(tables));
    }
    @Test
    void noKnownCatalogKeepsAnonymousReferencesAndPermitsUnambiguousPath() {
        var sale = ref(null, "sales", "vente"); var client = ref(null, "sales", "client");
        var fk = key(null, sale, client); var s = table(sale, null, fk); var c = table(client, null);
        var joins = resolve(s, "client", s, c);
        assertEquals(1, joins.size()); assertEquals(2, joins.getFirst().getConditions().size());
        assertNull(s.getTableReference().catalog()); assertNull(s.getForeignKeys().getFirst().primaryTable().catalog());
    }
    @Test
    void singleConnectionCatalogNormalizesForGraphWithoutMutatingRawMetadata() {
        var sale = ref(null, "sales", "vente"); var client = ref(null, "sales", "client");
        var fk = key(null, sale, client); var s = table(sale, "db1", fk); var c = table(ref("db1", "sales", "client"), "db1");
        var joins = resolve(c, "vente", s, c);
        assertEquals(1, joins.size()); assertEquals(2, joins.getFirst().getConditions().size());
        assertEquals(sale, s.getTableReference()); assertEquals(fk, s.getForeignKeys().getFirst());
        assertNull(s.getForeignKeys().getFirst().foreignTable().catalog()); assertNull(s.getForeignKeys().getFirst().primaryTable().catalog());
        assertEquals("db1", s.getConnectionCatalog());
    }
    @Test
    void anonymousEdgesExcludedButExplicitPathRemainsUsableWithMultipleCatalogs() {
        var sale = ref("db1", "sales", "vente"); var client = ref("db1", "sales", "client");
        var anonA = ref(null, "sales", "anonymous_sale"); var anonB = ref(null, "sales", "anonymous_client");
        var s = table(sale, null, key("fk", sale, client)); var c = table(client, null);
        var ambiguous = table(anonA, null, key("anon", anonA, anonB)); var other = table(ref("db2", "sales", "other"), null);
        var joins = resolve(s, "client", s, c, ambiguous, other);
        assertEquals(1, joins.size()); assertEquals("client", joins.getFirst().getTable());
        assertThrows(IllegalArgumentException.class, () -> resolve(s, "anonymous_client", s, c, ambiguous, other));
    }
    @Test
    void sourceWithoutReferenceCannotBeGuessedEvenIfOnlyOneMatchingEdgeSurvives() {
        var client = ref("db1", "sales", "client"); var sale = ref("db1", "sales", "vente");
        var s = table(client, null); s.setTableReference(null);
        var v = table(sale, null, key("fk", sale, client)); var other = table(ref("db2", "sales", "other"), null);
        var e = assertThrows(IllegalArgumentException.class, () -> resolve(s, "vente", s, v, other));
        assertTrue(e.getMessage().contains("catalog"));
    }
    @Test
    void sourceWithAnonymousReferenceCannotBeGuessedWithSeveralCatalogs() {
        var client = ref(null, "sales", "client"); var sale = ref("db1", "sales", "vente");
        var s = table(client, null); var v = table(sale, null, key("fk", sale, ref("db1", "sales", "client")));
        var other = table(ref("db2", "sales", "other"), null);
        assertThrows(IllegalArgumentException.class, () -> resolve(s, "vente", s, v, other));
    }
    @Test
    void explicitDifferentCatalogAndDifferentSchemaCannotBeJoined() {
        var sale = ref("db1", "sales", "vente");
        var catalogClient = ref("db2", "sales", "client");
        var schemaClient = ref("db1", "archive", "client");
        var a = table(sale, null, key("a", sale, catalogClient));
        var b = table(sale, null, key("b", sale, schemaClient));
        assertThrows(IllegalArgumentException.class, () -> resolve(a, "client", a, table(catalogClient, null)));
        assertThrows(IllegalArgumentException.class, () -> resolve(b, "client", b, table(schemaClient, null)));
    }
}
