package org.labs.genesis.connexion.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.labs.genesis.config.langage.Framework;
import org.labs.genesis.config.langage.Language;
import org.labs.genesis.config.langage.generator.sync.models.TableGenerationModel;
import org.labs.genesis.connexion.Credentials;
import org.labs.genesis.connexion.Database;
import org.labs.genesis.exceptions.InvalipRelationParameter;
import org.labs.genesis.frontend.FrontendLanguage;
import org.labs.utils.StringUtils;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;


@Setter
@Getter
@NoArgsConstructor
@ToString
public class TableMetadata {
    private Database database;
    private String tableName;
    private ColumnMetadata[] columns;
    private ColumnMetadata primaryColumn;
    private List<ColumnMetadata> primaryColumns = new ArrayList<>();
    private String className;
    private Boolean isView;
    private Boolean hasFk = false;
    private List<ForeignKeyMetadata> foreignKeys;
    private ForeignKeyMetadata.TableReference tableReference;
    private String connectionCatalog;

    // relation mere fille
    private Boolean isParent = false;
    private Boolean isChild = false;
    private List<ChildTableMetadata> childTables = new ArrayList<>();
    private List<ParentTableMetadata> parentTables = new ArrayList<>();


    public void setColumnsFrontendTypes(FrontendLanguage frontendLanguage,Database database)
    {
        for(ColumnMetadata column : columns)
        {
            column.setFrontEndType(frontendLanguage,database);
            column.setFrontEndReferencedColumnType(frontendLanguage,database);
        }
    }

    public void initialize(Connection connex, Credentials credentials, Database database, Language language, Framework framework) throws SQLException, ClassNotFoundException {
        boolean opened = false;
        Connection connect = connex;

        if (connect == null || connect.isClosed()) {
            connect = database.getConnection(credentials);
            opened = true;
        }
        try {
            DatabaseMetaData metaData = connect.getMetaData();

            String driverName = metaData.getDriverName();
            String driverVersion = metaData.getDriverVersion();

            database.setDriverName(driverName);
            database.setDriverVersion(driverVersion);
            database.setDatabaseMajorVersion(metaData.getDatabaseMajorVersion());

            setDatabase(database);
            String tableName = getTableName();
            //Initialise l'entité en le considérant comme table
            setIsView(false);

            List<ColumnMetadata> listeCols = database.fetchColumns(metaData, tableName, language,connect,framework);
            fetchPrimaryKeys(metaData, tableName, listeCols);
            fetchForeignKeys(metaData, tableName, language, listeCols);

            setClassName(
                    Stream.of(tableName)
                            .map(String::toLowerCase)
                            .map(StringUtils::toCamelCase)
                            .map(StringUtils::majStart)
                            .map(StringUtils::removeLastS)
                            .findFirst()
                            .orElse("")
            );
            setColumns(listeCols.toArray(new ColumnMetadata[0]));

        } finally {
            if (opened && !connect.isClosed()) {
                connect.close();
            }
        }
    }

    public List<String> getAllTableNames(Database database, Connection connection) throws SQLException {
        return database.getAllTableNames(connection);
    }

    public List<String> getAllViewNames(Database database, Connection connection) throws SQLException {
        return database.getAllViewNames(connection);
    }

    public List<TableMetadata> initializeTableType(List<String> tableTypeNames, Connection connex, Credentials credentials, Database database, Language language, boolean isView,Framework framework) throws SQLException, ClassNotFoundException {
        List<TableMetadata> tableMetadataList = new ArrayList<>();
        boolean opened = false;
        Connection connect = connex;

        if (connect == null || connect.isClosed()) {
            connect = database.getConnection(credentials);
            opened = true;
        }

        try {
            if (tableTypeNames == null || tableTypeNames.isEmpty()) {
                if (isView) {
                    tableTypeNames = getAllViewNames(database, connect);
                } else {
                    tableTypeNames = getAllTableNames(database, connect);
                }
            }

            for (String tableTypeName : tableTypeNames) {
                TableMetadata tableMetadata = new TableMetadata();
                tableMetadata.setTableName(tableTypeName);
                tableMetadata.initialize(connect, credentials, database, language, framework);
                tableMetadata.setIsView(isView);
                tableMetadata.setPKForView();
                tableMetadataList.add(tableMetadata);
            }
        } finally {
            if (opened && !connect.isClosed()) {
                connect.close();
            }
        }

        return tableMetadataList;
    }


    public List<TableMetadata> initializeTables(List<String> tableNames, Connection connex, Credentials credentials, Database database, Language language,Framework framework) throws SQLException, ClassNotFoundException {
        return initializeTableType(tableNames, connex, credentials, database, language, false,framework);
    }

    public List<TableMetadata> initializeViews(List<String> viewNames, Connection connex, Credentials credentials, Database database, Language language,Framework framework) throws SQLException, ClassNotFoundException {
        return initializeTableType(viewNames, connex, credentials, database, language, true,framework);
    }

    private void fetchPrimaryKeys(DatabaseMetaData metaData, String tableName, List<ColumnMetadata> columns) throws SQLException {
        String schema = database.resolveSchema(metaData.getConnection());
        List<ColumnMetadata> detectedPrimaryColumns = new ArrayList<>();

        try (ResultSet primaryKeys = metaData.getPrimaryKeys(null, schema, tableName)) {
            while (primaryKeys.next()) {
                String pkColumnName = primaryKeys.getString("COLUMN_NAME");

                for (ColumnMetadata column : columns) {
                    if (column.getReferencedColumn().equalsIgnoreCase(pkColumnName)) {
                        column.setPrimary(true);
                        column.getValidationAnnotations().remove("notNull");
                        detectedPrimaryColumns.add(column);
                        break;
                    }
                }
            }
        }
        setPrimaryColumns(detectedPrimaryColumns);
        System.out.println(
                "[Genesis] Table "
                        + tableName
                        + " - Primary keys : "
                        + detectedPrimaryColumns.stream()
                        .map(
                                ColumnMetadata
                                        ::getReferencedColumn
                        )
                        .toList()
        );
        if (detectedPrimaryColumns.size() == 1) {
            setPrimaryColumn(detectedPrimaryColumns.get(0));
        } else {
            setPrimaryColumn(null);
        }
    }

    public boolean hasPrimaryKey() {
        return primaryColumns != null && !primaryColumns.isEmpty();
    }

    public boolean hasCompositePrimaryKey() {
        return primaryColumns != null && primaryColumns.size() > 1;
    }

    public boolean hasSimplePrimaryKey() {
        return primaryColumns != null && primaryColumns.size() == 1;
    }

    public void setPKForView()  {
        if(!isView) return;
        setPrimaryColumns(new ArrayList<>());
        for (ColumnMetadata column : columns) {
            if (column.getReferencedColumn().equalsIgnoreCase("id")) {
                column.setPrimary(true);
                setPrimaryColumn(column);
                getPrimaryColumns().add(column);
                return;
            }
        }
        if(columns.length>0){
            columns[0].setPrimary(true);
            setPrimaryColumn(columns[0]);
            getPrimaryColumns().add(columns[0]);
        }
    }

    private void fetchForeignKeys(DatabaseMetaData metaData, String tableName, Language language, List<ColumnMetadata> listeCols) throws SQLException {
        String schema = database.resolveSchema(metaData.getConnection());

        String catalog = metaData.getConnection().getCatalog();
        this.connectionCatalog = catalog;

        this.tableReference = new ForeignKeyMetadata.TableReference(catalog, schema, tableName);

        List<ForeignKeyMetadata.Row> foreignKeyRows = new ArrayList<>();

        this.foreignKeys = null;

        try (ResultSet foreignKeys = metaData.getImportedKeys(catalog, schema, tableName)) {

            while (foreignKeys.next()) {
                ForeignKeyMetadata.Row row = ForeignKeyMetadata.Row.from(foreignKeys);
                foreignKeyRows.add(row);
                String fkColumnName = row.column().foreignColumn();
                String pkTableName = row.primaryTable().name();
                String pkColumnName = row.column().primaryColumn();
                
                for (ColumnMetadata field : listeCols) {
                    if (field.getReferencedColumn().equalsIgnoreCase(fkColumnName)) {
                        setHasFk(true);
                        field.setForeign(true);

                        field.setReferencedColumn(field.getReferencedColumn());
                        field.setReferencedColumnType(field.getReferencedColumnType());
                        field.setReferencedPrimaryKeyColumn(pkColumnName.transform(StringUtils::toCamelCase));
                        field.setColumnType(StringUtils.toCamelCase(field.getType()));
                        field.setName(
                                field.getName()
                                        .transform(StringUtils::toCamelCase)
                                        .transform(name -> name + (StringUtils.majStart(StringUtils.toCamelCase(pkTableName.toLowerCase())))
                                        ));
                        field.setReferencedTable(pkTableName.transform(StringUtils::toCamelCase));

                        // IMPORTANT : On réutilise le même schéma résolu pour la sous-requête getColumns
                        try (ResultSet pkColumn = metaData.getColumns(row.primaryTable().catalog(), row.primaryTable().schema(), pkTableName, pkColumnName)) {
                            if (pkColumn.next()) {
                                String databaseType = database.getDatabaseType(pkColumn);
                                String languageType = language.getTypes().get(databaseType);
                                field.setDatabaseColumnType(databaseType);
                                field.setReferencedColumnType(languageType);
                            }
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }

                        field.setType(pkTableName
                                .transform(StringUtils::toCamelCase)
                                .transform(StringUtils::removeLastS)
                                .transform(StringUtils::majStart)
                        );
                    }
                }
            }
        }
        this.foreignKeys = ForeignKeyMetadata.group(foreignKeyRows);
        if (!foreignKeyRows.isEmpty()) {
            var sourceReferences = foreignKeyRows.stream()
                    .map(ForeignKeyMetadata.Row::foreignTable)
                    .distinct()
                    .toList();

            if (sourceReferences.size() != 1) {
                throw new SQLException("Ambiguous table identity: " + tableName);
            }

            this.tableReference = sourceReferences.get(0);
        }
    }

    public List<ColumnMetadata> getForeignKeysColumns() {
        List<ColumnMetadata> foreignKeys = new ArrayList<>();
        for (ColumnMetadata column : columns) {
            if (column.isForeign()) {
                foreignKeys.add(column);
            }
        }
        return foreignKeys;
    }

    public ColumnMetadata findForeingKeyColumnByClassName(String className) {
        for (ColumnMetadata column : columns) {
            if (column.isForeign() && column.getType().equalsIgnoreCase(className)) {
                return column;
            }
        }
        return null;
    }

    public void addChild(TableMetadata child, Boolean mandatory, Boolean hasForm) throws InvalipRelationParameter {
        if (childTables == null) { setChildTables(new ArrayList<>());}
        if (child == null)  throw new InvalipRelationParameter("Parameter cannot be set on parent with null child");
        List<ColumnMetadata> fkColumns = child.findForeignKeyColumnsByClassName(this.getClassName());

        if (fkColumns.isEmpty()) {
            throw new InvalipRelationParameter("Parameter cannot be set with invalid columns");
        }
        for (ColumnMetadata fkColumn : fkColumns) {
            ChildTableMetadata childTableMetadata = new ChildTableMetadata(child, mandatory, hasForm, fkColumn);
            if (!childTables.contains(childTableMetadata)) {
                fkColumn.setIsParentForeignKey(true);
                this.childTables.add(childTableMetadata);
            }
        }
        this.setIsParent(true);
    }

    public void addParentTable(TableMetadata parentTable) throws InvalipRelationParameter{
        if (parentTables == null) { setParentTables(new ArrayList<>());}
        if (parentTable == null)  throw new InvalipRelationParameter("Parameter cannot be set on child with null parent");
        List<ColumnMetadata> fkColumns = this.findForeignKeyColumnsByClassName(parentTable.getClassName());

        if (fkColumns.isEmpty()) {
            throw new InvalipRelationParameter("Parameter cannot be set with invalid columns");
        }
        for (ColumnMetadata fkColumn : fkColumns) {
            ParentTableMetadata parentTableMetadata = new ParentTableMetadata(parentTable, fkColumn);

            if (!parentTables.contains(parentTableMetadata)) {
                fkColumn.setIsParentForeignKey(true);
                this.parentTables.add(parentTableMetadata);
            }
        }
        this.setIsChild(true);
    }

    public TableGenerationModel generateGenerationModel(
    ) {
        return new TableGenerationModel(this);
    }



    /**
     * Résout le nom du schéma pour les appels JDBC Oracle.
     * Oracle stocke les identifiants non-quotés en MAJUSCULES.
     * Les identifiants quotés ("...") conservent leur casse exacte.
     */
    private String resolveOracleSchema() {
        String schema = database.getCredentials().getSchemaName();
        
        // Si le schéma est vide ou null, on utilise l'utilisateur connecté comme schéma par défaut
        if (schema == null || schema.isEmpty()) {
            schema = database.getCredentials().getUser();
        }
        
        // Sécurité anti-null
        if (schema == null) {
            return null;
        }

        // Si le schéma contient déjà des minuscules, cela signifie 
        // qu'il a été créé avec des guillemets doubles ("MonSchema") → on respecte la casse exacte
        if (!schema.equals(schema.toUpperCase())) {
            return schema; 
        }
        
        // Sinon, c'est un identifiant standard Oracle → majuscules obligatoires pour JDBC
        return schema.toUpperCase();
    }

    public List<ColumnMetadata> findForeignKeyColumnsByClassName(String className) {
        List<ColumnMetadata> foreignKeys = new ArrayList<>();
        for (ColumnMetadata column : columns) {
            if (column.isForeign() && column.getType() != null && column.getType().equalsIgnoreCase(className)) {
                foreignKeys.add(column);
            }
        }
        return foreignKeys;
    }
}
