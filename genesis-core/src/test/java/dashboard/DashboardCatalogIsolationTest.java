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

class DashboardCatalogIsolationTest {
    private static TableReference ref(String catalog, String schema, String table) { return new TableReference(catalog, schema, table); }
    private static ForeignKeyMetadata fk(String name, TableReference from, TableReference to) {
        return new ForeignKeyMetadata(name, from, to, List.of(new ColumnPair(1, "id_ref", "id")));
    }
    private static TableMetadata table(TableReference reference, ForeignKeyMetadata... keys) {
        TableMetadata table = new TableMetadata();
        table.setTableName(reference.name());
        table.setTableReference(reference);
        table.setColumns(new ColumnMetadata[0]);
        table.setForeignKeys(List.of(keys));
        table.setHasFk(keys.length > 0);
        return table;
    }
    private static List<DashboardJoin> resolve(TableMetadata source, String target, TableMetadata... tables) {
        DashboardVisualization visualization = new DashboardVisualization();
        visualization.getFields().add(new DashboardField("target", target + ".id", DashboardFieldRole.DIMENSION));
        return DashboardJoinResolver.resolve(visualization, source, List.of(tables));
    }
    @Test
    void oneKnownCatalogNormalizesLegacyMissingCatalogForInverseJoin() {
        var sale = ref(null, "sales", "vente");
        var client = ref(null, "sales", "client");
        var sales = table(sale, fk("fk", sale, client));
        var clients = table(ref("db1", "sales", "client"));
        assertEquals(1, resolve(clients, "vente", sales, clients).size());
    }
    @Test
    void explicitDifferentCatalogIsNeverReplacedByDefault() {
        var sale = ref("db1", "sales", "vente");
        var wrongClient = ref("db2", "sales", "client");
        var source = table(sale, fk("fk", sale, wrongClient));
        assertThrows(IllegalArgumentException.class, () -> resolve(source, "client", source, table(wrongClient)));
    }
    @Test
    void twoKnownCatalogsDoNotImputeOneToAnonymousReferences() {
        var sale = ref(null, "sales", "vente");
        var anonymousClient = ref(null, "sales", "client");
        var source = table(ref("db1", "sales", "client"));
        var sales = table(sale, fk("fk", sale, anonymousClient));
        var other = table(ref("db2", "sales", "unrelated"));
        assertThrows(IllegalArgumentException.class, () -> resolve(source, "vente", source, sales, other));
    }
    @Test
    void nullIsNotWildcardWhenSeveralCatalogsAreKnown() {
        var sourceRef = ref(null, "sales", "client");
        var sale = ref("db1", "sales", "vente");
        var knownClient = ref("db1", "sales", "client");
        var source = table(sourceRef);
        var sales = table(sale, fk("fk", sale, knownClient));
        var other = table(ref("db2", "sales", "unrelated"));
        assertThrows(IllegalArgumentException.class, () -> resolve(source, "vente", source, sales, other));
    }
    @Test
    void anonymousIntermediateReferencesDoNotCreateAnAmbiguousPathAcrossKnownCatalogs() {
        var sale = ref(null, "sales", "vente");
        var anonymousClient = ref(null, "sales", "client");
        var anonymousRegion = ref(null, "sales", "region");
        var source = table(sale, fk("fk_sale", sale, anonymousClient));
        var ambiguousClient = table(anonymousClient, fk("fk_region", anonymousClient, anonymousRegion));
        var db1 = table(ref("db1", "sales", "client"));
        var db2 = table(ref("db2", "sales", "client"));
        assertThrows(IllegalArgumentException.class,
                () -> resolve(source, "region", source, ambiguousClient, table(anonymousRegion), db1, db2));
    }
}
