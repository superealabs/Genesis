package org.labs.genesis.config;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.labs.genesis.config.git.GitConfiguration;
import org.labs.genesis.config.langage.*;
import org.labs.genesis.config.langage.generator.indicator.IntellijGenerationProcess;
import org.labs.genesis.config.langage.generator.project.ProjectGenerator;
import org.labs.genesis.config.langage.generator.sync.report.FrontendChangeReport;
import org.labs.genesis.config.langage.generator.sync.report.WebApiChangeReport;
import org.labs.genesis.connexion.Credentials;
import org.labs.genesis.connexion.Database;
import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.connexion.model.RelationParameter;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.dashboard.model.DashboardConfiguration;
import org.labs.genesis.exceptions.InvalipRelationParameter;
import org.labs.genesis.frontend.FrontendLanguage;
import org.labs.genesis.frontend.generator.FrontendFramework;
import org.labs.utils.StringUtils;

import java.sql.Connection;
import java.sql.SQLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

@Getter
@Setter
@ToString
public class ProjectGenerationContext {

    public static final String COMPONENT_MODEL = "Model";
    public static final String COMPONENT_DAO = "DAO";
    public static final String COMPONENT_SERVICE = "Service";
    public static final String COMPONENT_CONTROLLER = "Controller";
    public static  final String FRONTEND_COMPONENT_MODEL = "Model";
    public static  final String FRONTEND_COMPONENT_SERVICE = "Service";
    public static  final String FRONTEND_COMPONENT = "Components";
    public IntellijGenerationProcess generationProcess;
    public String frontendPort;
    private Database database;
    private Language language;
    private Framework framework;
    private Project project;
    private Credentials credentials;
    private String destinationFolder;
    private String resolvedProjectRootFolder;
    private String projectName;
    private String groupLink;
    private String projectPort;
    private String projectDescription;
    private Map<String, Object> languageConfiguration;
    private Map<String, Object> frameworkConfiguration;
    private List<String> entityNames;
    private List<String> viewNames;
    private List<TableMetadata> entityTables;
    private List<TableMetadata> viewTables;
    private List<RelationParameter> relationParameters;
    private Connection connection;
    private List<String> generationOptions;
    private List<String> frontendGenerationOptions;
    private boolean generateProjectStructure = true;
    // Frontend Generation
    private  boolean generateFrontendApp = true;
    private  boolean generateFrontendSkeletons = true;
    private  boolean generateFrontendStructure = true;
    private FrontendFramework frontendFramework;
    private FrontendLanguage frontendLanguage;
    private String webappFolder = "webapp";
    // FrameworkMVC specific configurations
    private  boolean generateViewsTemplates = true;
    private ViewsTemplate viewsTemplate;
    private GitConfiguration gitConfiguration;
    private DashboardConfiguration dashboardConfiguration;

    public ProjectGenerationContext() {
        this.generationProcess = new IntellijGenerationProcess();
        this.frontendGenerationOptions = getAllFrontendGenerationOptions();
    }

    public ProjectGenerationContext duplicateWithNoTables() {
        ProjectGenerationContext copy = new ProjectGenerationContext();
        copy.setFrontendPort(this.frontendPort);
        copy.setDatabase(this.database);
        copy.setLanguage(this.language);
        copy.setFramework(this.framework);
        copy.setProject(this.project);
        copy.setCredentials(this.credentials);
        copy.setDestinationFolder(this.destinationFolder);
        copy.setResolvedProjectRootFolder(this.resolvedProjectRootFolder);
        copy.setProjectName(this.projectName);
        copy.setGroupLink(this.groupLink);
        copy.setProjectPort(this.projectPort);
        copy.setProjectDescription(this.projectDescription);
        copy.setFrameworkConfiguration(this.frameworkConfiguration);
        copy.setLanguageConfiguration(this.languageConfiguration);
        copy.setEntityNames(new ArrayList<>());
        copy.setViewNames(new ArrayList<>());
        copy.setRelationParameters(new ArrayList<>(this.getRelationParameters()));
        copy.setGenerationOptions(new ArrayList<>(this.getGenerationOptions()));
        copy.setFrontendGenerationOptions(new ArrayList<>(this.getFrontendGenerationOptions()));
        copy.setGenerationProcess(this.generationProcess);
        copy.setGenerateProjectStructure(this.generateProjectStructure);
        copy.setGenerateFrontendApp(this.generateFrontendApp);
        copy.setFrontendFramework(this.frontendFramework);
        copy.setFrontendLanguage(this.frontendLanguage);
        copy.setConnection(this.connection);
        copy.setViewsTemplate(this.viewsTemplate);
        copy.setDashboardConfiguration(this.dashboardConfiguration);
        copy.setGenerateViewsTemplates(this.generateViewsTemplates);
        return copy;
    }

    public ProjectGenerationContext setDatabase(Database database) {
        this.database = database;
        return this;
    }

    public ProjectGenerationContext setLanguage(Language language) {
        this.language = language;
        return this;
    }

    public ProjectGenerationContext setFramework(Framework framework) {
        this.framework = framework;
        return this;
    }

    public ProjectGenerationContext setProject(Project project) {
        this.project = project;
        return this;
    }

    public ProjectGenerationContext setCredentials(Credentials credentials) {
        this.credentials = credentials;
        return this;
    }

    public ProjectGenerationContext setDestinationFolder(String destinationFolder) {
        this.destinationFolder = destinationFolder;
        return this;
    }

    public ProjectGenerationContext setProjectName(String projectName) {
        this.projectName = projectName;
        return this;
    }

    public ProjectGenerationContext setGroupLink(String groupLink) {
        this.groupLink = groupLink;
        return this;
    }

    public ProjectGenerationContext setConnection(Connection connection) {
        this.connection = connection;
        return this;
    }

    @JsonIgnore
    public void setEntityTables(Connection connection) throws SQLException, ClassNotFoundException {
        this.entityTables = database.getEntitiesByNames(this.getEntityNames(), connection, credentials, language, framework);
    }
    public void setEntityTables(List<TableMetadata> tables){
        this.entityTables = tables;
    }
    public void setViewTables(List<TableMetadata> views){
        this.viewTables = views;
    }

    @JsonIgnore
    public void setViewTables(Connection connection) throws SQLException, ClassNotFoundException {
        this.viewTables = database.getViewsByNames(this.getViewNames(), connection, credentials, language, framework);
    }
    public  void setTables(){
        try {
            setEntityTables(connection);
            setViewTables(connection);
        } catch (SQLException | ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
    }

    public void setEntityNamesFromTables(List<TableMetadata> entityTables) {
        List<String> entityNames = new ArrayList<>();
        for (TableMetadata table : entityTables) {
            entityNames.add(table.getTableName());
        }
        setEntityNames(entityNames);
    }

    public void setViewNamesFromTables(List<TableMetadata> viewTables) {
        List<String> viewNames = new ArrayList<>();
        for (TableMetadata table : viewTables) {
            viewNames.add(table.getTableName());
        }
        setViewNames(viewNames);
    }

    public Dictionary<String, List<TableMetadata>> splitTableByRelations() {
        Dictionary<String, List<TableMetadata>> splitTables = new java.util.Hashtable<>();
        List<TableMetadata> childTables = new java.util.ArrayList<>();

        if (this.entityTables == null) {
            splitTables.put("PARENTS", new java.util.ArrayList<>());
            splitTables.put("CHILDS", childTables);
            return splitTables;
        }

        for (TableMetadata table : this.entityTables) {
            if (table.getHasFk()) {
                childTables.add(table);
            }
        }

        splitTables.put("PARENTS", this.entityTables);
        splitTables.put("CHILDS", childTables);
        return splitTables;
    }

    public List<RelationParameter> reconcileRelationParameters() {
        List<RelationParameter> compatibleRelations = new ArrayList<>();
        if (relationParameters != null && entityTables != null) {
            for (RelationParameter relation : relationParameters) {
                if (relation != null && findTableByName(relation.getParentTable(), entityTables) != null
                        && findTableByName(relation.getChildTable(), entityTables) != null
                        && !compatibleRelations.contains(relation)) {
                    compatibleRelations.add(relation);
                }
            }
        }
        relationParameters = compatibleRelations;
        return autoDetectRelationParameters();
    }

    public List<RelationParameter> autoDetectRelationParameters() {
        if (this.relationParameters == null) {
            this.relationParameters = new ArrayList<>();
        }
        if (this.entityTables == null || this.entityTables.isEmpty()) {
            return this.relationParameters;
        }

        for (TableMetadata childTable : this.entityTables) {
            if (childTable == null || childTable.getColumns() == null) continue;
            for (ColumnMetadata col : childTable.getColumns()) {
                if (col != null && col.isForeign() && col.getReferencedTable() != null) {
                    String refTableName = col.getReferencedTable();
                    TableMetadata parentTable = findTableByName(refTableName, this.entityTables);
                    if (parentTable != null && !parentTable.equals(childTable)) {
                        boolean isMandatory = !col.isNullable();
                        boolean hasForm = true;
                        RelationParameter autoRelation = new RelationParameter(
                                parentTable.getTableName(),
                                childTable.getTableName(),
                                isMandatory,
                                hasForm
                        );
                        if (!this.relationParameters.contains(autoRelation)) {
                            this.relationParameters.add(autoRelation);
                        }
                    }
                }
            }
        }
        return this.relationParameters;
    }

    public void applyWebApiChangeReport(WebApiChangeReport webApiChangeReport){
        if (this.getFramework() == null){
            return;
        }
        resetFramework();
        if (this.getFramework().getModel() != null){
            this.getFramework().getModel().setToGenerate(webApiChangeReport.getGenerateModel());
        }
        if (this.getFramework().getModelDao() != null){
            this.getFramework().getModelDao().setToGenerate(webApiChangeReport.getGenerateDAO());
        }
        if (this.getFramework().getService() != null){
            this.getFramework().getService().setToGenerate(webApiChangeReport.getGenerateService());
        }
        if (this.getFramework().getController() != null){
            this.getFramework().getController().setToGenerate(webApiChangeReport.getGenerateController());
        }

        if (webApiChangeReport.generateAdditionalFiles){
            setGenerateProjectStructure(true);
        }
    }

    public void applyFrontendChangeReport(FrontendChangeReport frontendChangeReport){
        resetFrontendGenerationOptions();
        if (!frontendChangeReport.generateModel && this.getFrontendGenerationOptions().contains(FRONTEND_COMPONENT_MODEL)){
            this.getFrontendGenerationOptions().add(FRONTEND_COMPONENT_MODEL);
        }

        if (!frontendChangeReport.generateComponents && this.getFrontendGenerationOptions().contains(FRONTEND_COMPONENT)){
            this.getFrontendGenerationOptions().add(FRONTEND_COMPONENT);
        }

        if (!frontendChangeReport.generateService && this.getFrontendGenerationOptions().contains(FRONTEND_COMPONENT_SERVICE)){
            this.getFrontendGenerationOptions().add(FRONTEND_COMPONENT_SERVICE);
        }

        if (frontendChangeReport.generateAdditionalFiles){
            setGenerateFrontendStructure(true);
        }
    }

    public void resetFramework(){
        Framework framework = ProjectGenerator.findFrameworkById(this.getFramework().getId());
        this.setFramework(framework);
    }

    public void resetFrontendGenerationOptions(){
        this.setFrontendGenerationOptions(getAllFrontendGenerationOptions());
    }

    public List<String> getAllFrontendGenerationOptions(){
        List<String> allOptions = new ArrayList<>();
        allOptions.add(FRONTEND_COMPONENT);
        allOptions.add(FRONTEND_COMPONENT_MODEL);
        allOptions.add(FRONTEND_COMPONENT_SERVICE);
        return allOptions;
    }

    public TableMetadata findTableByName(String tableName, List<TableMetadata> tables) {
        if (tableName == null || tables == null) {
            return null;
        }
        for (TableMetadata table : tables) {
            if (table.getTableName().equalsIgnoreCase(tableName)) {
                return table;
            }
        }
        return null;
    }
    public List<TableMetadata> getAllTables(){
        List<TableMetadata> allTables = new ArrayList<>();
        if(this.entityTables != null){
            allTables.addAll(this.entityTables);
        }
        if(this.viewTables != null){
            allTables.addAll(this.viewTables);
        }
        return allTables;
    }

    public String getDestinationFolder() {
        return getProjectRootFolder();
    }

    public String getDestinationParentFolder() {
        return destinationFolder;
    }

    public String getProjectRootFolder() {
        if (resolvedProjectRootFolder != null && !resolvedProjectRootFolder.isBlank()) {
            return Path.of(resolvedProjectRootFolder).normalize().toString();
        }
        if (destinationFolder == null || destinationFolder.isBlank()) {
            return destinationFolder;
        }
        if (projectName == null || projectName.isBlank()) {
            return Path.of(destinationFolder).normalize().toString();
        }
        return Path.of(destinationFolder)
                .resolve(StringUtils.majStart(projectName))
                .normalize()
                .toString();
    }

    public void resolveSyncProjectRoot(Path contextDirectory) {
        if (contextDirectory == null) {
            throw new IllegalArgumentException("The synchronization project directory is required.");
        }

        Path contextRoot = contextDirectory.toAbsolutePath().normalize();
        Path directRoot = contextRoot;
        List<Path> historicalRoots = new ArrayList<>();
        if (projectName != null && !projectName.isBlank()) {
            for (String candidate : List.of(
                    projectName,
                    StringUtils.majStart(projectName),
                    StringUtils.toPascalCase(projectName))) {
                Path candidateRoot = contextRoot.resolve(candidate);
                if (!historicalRoots.contains(candidateRoot)) {
                    historicalRoots.add(candidateRoot);
                }
            }
        }

        boolean directSourceExists = Files.isDirectory(directRoot.resolve("src"));
        List<Path> existingHistoricalRoots = historicalRoots.stream()
                .filter(root -> Files.isDirectory(root.resolve("src")))
                .toList();

        if (directSourceExists && !existingHistoricalRoots.isEmpty()) {
            throw new IllegalStateException("Ambiguous project source tree: both "
                    + directRoot.resolve("src") + " and "
                    + existingHistoricalRoots.getFirst().resolve("src") + " exist.");
        }

        if (existingHistoricalRoots.size() > 1) {
            throw new IllegalStateException("Ambiguous project source tree: multiple historical roots exist: "
                    + existingHistoricalRoots);
        }

        if (!existingHistoricalRoots.isEmpty()) {
            resolvedProjectRootFolder = existingHistoricalRoots.getFirst().normalize().toString();
        } else if (directSourceExists) {
            resolvedProjectRootFolder = directRoot.normalize().toString();
        } else {
            throw new IllegalStateException("No source tree (src) found in project directory " + contextRoot);
        }

        destinationFolder = contextRoot.getParent() == null
                ? contextRoot.normalize().toString()
                : contextRoot.getParent().normalize().toString();
    }

    public void ensureTableMetadataLoaded() {
        if (database == null || connection == null
                || entityNames == null || entityNames.isEmpty()) {
            return;
        }
        if (entityTables == null || entityTables.isEmpty()) {
            setTables();
        }
    }

    public void refreshTableMetadataAfterFrameworkChange() {
        if (database == null || connection == null) {
            return;
        }
        if ((entityNames == null || entityNames.isEmpty()) && entityTables != null && !entityTables.isEmpty()) {
            setEntityNamesFromTables(entityTables);
        }
        if (entityNames == null || entityNames.isEmpty()) {
            return;
        }
        setTables();
    }

    public void invalidateTableMetadataAfterDatabaseChange() {
        entityNames = new ArrayList<>();
        viewNames = new ArrayList<>();
        entityTables = new ArrayList<>();
        viewTables = new ArrayList<>();
        relationParameters = new ArrayList<>();
    }

    public void applyTableRelations(){
        if (getRelationParameters() == null ){
            return;
        }
        List<RelationParameter> invalids = new ArrayList<>();
        for (RelationParameter relationParameter : this.getRelationParameters()) {
            try {
                relationParameter.setParameter(this);
            } catch (InvalipRelationParameter ex){
                invalids.add(relationParameter);
            }
        }

        for (RelationParameter relationParameter : invalids){
            this.getRelationParameters().remove(relationParameter);
        }
    }

    @JsonIgnore
    public void refreshTables() throws SQLException,ClassNotFoundException {

        if (database == null) {
            return;
        }

        try (Connection connection = database.getConnection(credentials)) {
            List<String> tables = database.getAllTableNames(connection);
            List<String> views = database.getAllViewNames(connection);

            setEntityNames(tables);
            setViewNames(views);
            setEntityTables(connection);
            setViewTables(connection);
        }
    }
}
