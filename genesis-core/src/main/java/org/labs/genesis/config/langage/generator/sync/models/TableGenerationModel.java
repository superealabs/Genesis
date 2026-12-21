package org.labs.genesis.config.langage.generator.sync.models;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.connexion.model.ForeignKeyMetadata;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TableGenerationModel {
    private String tableName;
    private ColumnMetadata primaryColumn;
    private ColumnMetadata[] columns;
    private String className;
    private Boolean hasFk;
    private List<ForeignKeyMetadata> foreignKeys;
    private ForeignKeyMetadata.TableReference tableReference;
    private String connectionCatalog;
    public TableGenerationModel(TableMetadata tableMetadata) {
        this.tableName = tableMetadata.getTableName();
        this.primaryColumn = tableMetadata.getPrimaryColumn();
        this.className = tableMetadata.getClassName();
        this.hasFk = tableMetadata.getHasFk();
        this.foreignKeys = tableMetadata.getForeignKeys();
        this.tableReference = tableMetadata.getTableReference();
        this.connectionCatalog = tableMetadata.getConnectionCatalog();
        this.columns = tableMetadata.getColumns();
    }


    public TableMetadata generateTableMetadata() {
        TableMetadata tableMetadata = new TableMetadata();
        tableMetadata.setTableName(tableName);
        tableMetadata.setPrimaryColumn(primaryColumn);
        tableMetadata.setColumns(columns);
        tableMetadata.setClassName(className);
        tableMetadata.setHasFk(hasFk);
        tableMetadata.setForeignKeys(foreignKeys);
        tableMetadata.setTableReference(tableReference);
        tableMetadata.setConnectionCatalog(connectionCatalog);
        return  tableMetadata;
    }
}
