package dashboard;

import org.junit.jupiter.api.Test;
import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.connexion.model.ForeignKeyMetadata;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.ColumnPair;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.TableReference;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.dashboard.query.DashboardPhysicalNames;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DashboardPhysicalNamesTest {
    private static ColumnMetadata column(String javaName, String physicalName) {
        ColumnMetadata column = new ColumnMetadata();
        column.setName(javaName);
        column.setReferencedColumn(physicalName);
        return column;
    }

    private static TableMetadata table(String name, String className, TableReference reference, ColumnMetadata... columns) {
        TableMetadata table = new TableMetadata();
        table.setTableName(name);
        table.setClassName(className);
        table.setTableReference(reference);
        table.setColumns(columns);
        return table;
    }

    @Test
    void resolvesPhysicalSnakeCaseAndLegacyJavaReferencesAcrossAnIndirectPath() {
        TableMetadata sale = table("vente", "Vente", new TableReference("db", "sales", "vente"),
                column("clientId", "client_id"), column("montantTotal", "montant_total"));
        TableMetadata client = table("client_final", "ClientFinal", new TableReference("db", "sales", "client_final"),
                column("id", "id"), column("nomComplet", "nom_complet"), column("regionId", "region_id"));
        TableMetadata region = table("region_finale", "RegionFinale", new TableReference("db", "sales", "region_finale"),
                column("id", "id"), column("libelleRegion", "libelle_region"));
        ForeignKeyMetadata saleClient = new ForeignKeyMetadata("fk_vente_client",
                new TableReference("db", "sales", "vente"), new TableReference("db", "sales", "client_final"),
                List.of(new ColumnPair(1, "client_id", "id")));
        ForeignKeyMetadata clientRegion = new ForeignKeyMetadata("fk_client_region",
                new TableReference("db", "sales", "client_final"), new TableReference("db", "sales", "region_finale"),
                List.of(new ColumnPair(1, "region_id", "id")));
        sale.setForeignKeys(List.of(saleClient));
        client.setForeignKeys(List.of(clientRegion));
        List<TableMetadata> tables = List.of(sale, client, region);

        assertSame(sale, DashboardPhysicalNames.findColumn("vente.client_id", sale, tables).table());
        assertEquals("client_id", DashboardPhysicalNames.findColumn("vente.client_id", sale, tables).column().getReferencedColumn());
        assertEquals("nom_complet", DashboardPhysicalNames.findColumn("clientFinal.nomComplet", sale, tables).column().getReferencedColumn());
        assertEquals("montant_total", DashboardPhysicalNames.findColumn("COLUMN:montant_total", sale, tables).column().getReferencedColumn());
        assertSame(client, DashboardPhysicalNames.findSource("clientFinal", tables));
        assertEquals("region_finale.libelle_region",
                DashboardPhysicalNames.findColumn("regionFinale.libelleRegion", sale, tables).qualifiedName());
    }

    @Test
    void parsesDelimitedIdentifiersWithDotsSpacesAndEscapedDelimiters() {
        TableMetadata unusual = table("Order.History", "OrderHistory", new TableReference("db", "sales", "Order.History"),
                column("amount", "Net Amount"), column("quoted", "column\"name"), column("bracket", "column]name"));
        List<TableMetadata> tables = List.of(unusual);

        assertEquals("Net Amount", DashboardPhysicalNames.findColumn("\"Order.History\".\"Net Amount\"", unusual, tables)
                .column().getReferencedColumn());
        assertEquals("column\"name", DashboardPhysicalNames.findColumn("\"Order.History\".\"column\"\"name\"", unusual, tables)
                .column().getReferencedColumn());
        assertEquals("column]name", DashboardPhysicalNames.findColumn("[Order.History].[column]]name]", unusual, tables)
                .column().getReferencedColumn());
        assertEquals("Net Amount", DashboardPhysicalNames.findColumn("`Order.History`.`Net Amount`", unusual, tables)
                .column().getReferencedColumn());
    }

    @Test
    void delimitedCaseDistinguishesColumnsAndSchemaScopesHomonymousTables() {
        TableMetadata source = table("vente", "Vente", new TableReference("db", "sales", "vente"),
                column("upper", "Value"), column("lower", "value"));
        TableMetadata local = table("client", "Client", new TableReference("db", "sales", "client"), column("id", "id"));
        TableMetadata archive = table("client", "ClientArchive", new TableReference("db", "archive", "client"),
                column("id", "id"), column("archiveOnly", "archive_only"));

        assertEquals("upper", DashboardPhysicalNames.findColumn("vente.\"Value\"", source, List.of(source, local, archive))
                .column().getName());
        assertEquals("lower", DashboardPhysicalNames.findColumn("vente.\"value\"", source, List.of(source, local, archive))
                .column().getName());
        assertSame(local, DashboardPhysicalNames.findColumn("client.id", source, List.of(source, local, archive)).table());
        assertThrows(IllegalArgumentException.class,
                () -> DashboardPhysicalNames.findColumn("vente.Unknown", source, List.of(source, local, archive)));
    }

    @Test
    void rejectsDuplicatePhysicalTableAndColumnCandidates() {
        TableMetadata source = table("vente", "Vente", new TableReference("db", "sales", "vente"),
                column("id", "id"));
        TableMetadata first = table("client", "Client", new TableReference("db", "sales", "client"), column("id", "id"));
        TableMetadata duplicate = table("client", "ClientRecord", new TableReference("db", "sales", "client"), column("id", "id"));

        assertThrows(IllegalArgumentException.class,
                () -> DashboardPhysicalNames.findColumn("client.id", source, List.of(source, first, duplicate)));
        assertThrows(IllegalArgumentException.class,
                () -> DashboardPhysicalNames.findColumn("missing", source, List.of(source)));
    }
}
