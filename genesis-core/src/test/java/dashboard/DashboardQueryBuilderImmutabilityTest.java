package dashboard;

import org.junit.jupiter.api.Test;
import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.connexion.model.ForeignKeyMetadata;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.ColumnPair;
import org.labs.genesis.connexion.model.ForeignKeyMetadata.TableReference;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.dashboard.model.*;
import org.labs.genesis.dashboard.query.DashboardQueryBuilder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.labs.genesis.dashboard.model.DashboardEnums.*;

class DashboardQueryBuilderImmutabilityTest {
    private static ColumnMetadata column(String property, String physical, String type) {
        ColumnMetadata column = new ColumnMetadata();
        column.setName(property);
        column.setReferencedColumn(physical);
        column.setType(type);
        column.setColumnType(type);
        return column;
    }

    @Test
    void buildingPlanResolvesPhysicalColumnsWithoutChangingJavaCrudMetadataOrConfiguration() {
        TableMetadata sale = new TableMetadata();
        sale.setTableName("vente");
        sale.setClassName("Vente");
        sale.setTableReference(new TableReference("db", "sales", "vente"));
        ColumnMetadata amountColumn = column("montant", "montant", "BigDecimal");
        amountColumn.setNumeric(true);
        sale.setColumns(new ColumnMetadata[]{column("clientId", "client_id", "Integer"), amountColumn});
        TableMetadata client = new TableMetadata();
        client.setTableName("client_final");
        client.setClassName("ClientFinal");
        client.setTableReference(new TableReference("db", "sales", "client_final"));
        ColumnMetadata fullName = column("nomComplet", "nom_complet", "String");
        fullName.setText(true);
        client.setColumns(new ColumnMetadata[]{column("id", "id", "Integer"), fullName});
        ForeignKeyMetadata relation = new ForeignKeyMetadata("fk_vente_client",
                sale.getTableReference(), client.getTableReference(), List.of(new ColumnPair(1, "client_id", "id")));
        sale.setForeignKeys(List.of(relation));

        DashboardVisualization original = new DashboardVisualization();
        original.setType(DashboardVisualizationType.BAR_VERTICAL);
        original.setDataSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        original.getFields().add(new DashboardField("clientName", "clientFinal.nomComplet", DashboardFieldRole.DIMENSION));
        DashboardField amount = new DashboardField("total", "vente.montant", DashboardFieldRole.MEASURE);
        amount.setStatistic(StatisticType.SUM);
        original.getFields().add(amount);
        DashboardFilter filter = new DashboardFilter("clientFinal.nomComplet", "is", "A", DashboardLogicalOperator.AND);
        original.getQueryOptions().getFilters().add(filter);
        original.getQueryOptions().getSorts().add(new DashboardSort("clientName", DashboardSortDirection.ASC));

        List<String> originalFieldNames = original.getFields().stream().map(DashboardField::getColumnName).toList();
        List<String> javaProperties = List.of(sale.getColumns()[0].getName(), sale.getColumns()[1].getName(),
                client.getColumns()[0].getName(), client.getColumns()[1].getName());
        List<String> javaTypes = List.of(sale.getColumns()[0].getType(), sale.getColumns()[1].getType(),
                client.getColumns()[0].getType(), client.getColumns()[1].getType());
        List<ForeignKeyMetadata> relations = List.copyOf(sale.getForeignKeys());

        var plan = DashboardQueryBuilder.build(original, sale, List.of(sale, client));

        assertEquals(List.of("client_final.nom_complet", "vente.montant"),
                plan.getSelections().stream().map(selection -> selection.getColumnName()).toList());
        assertEquals("clientFinal.nomComplet", original.getFields().getFirst().getColumnName());
        assertEquals(originalFieldNames, original.getFields().stream().map(DashboardField::getColumnName).toList());
        assertEquals("clientFinal.nomComplet", filter.getColumnName());
        assertEquals("clientFinal.nomComplet", ((DashboardFilter) original.getQueryOptions().getFilters().getFirst()).getColumnName());
        assertEquals("clientName", original.getQueryOptions().getSorts().getFirst().getColumnName());
        assertEquals("Vente", sale.getClassName());
        assertEquals("ClientFinal", client.getClassName());
        assertEquals(javaProperties, List.of(sale.getColumns()[0].getName(), sale.getColumns()[1].getName(),
                client.getColumns()[0].getName(), client.getColumns()[1].getName()));
        assertEquals(javaTypes, List.of(sale.getColumns()[0].getType(), sale.getColumns()[1].getType(),
                client.getColumns()[0].getType(), client.getColumns()[1].getType()));
        assertEquals(relations, sale.getForeignKeys());
        assertEquals(List.of("client_final"), plan.getJoins().stream().map(join -> join.getTable()).toList());
    }
}
