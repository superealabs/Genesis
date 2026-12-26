package org.labs.genesis.config.langage.generator.project;

import org.labs.genesis.config.Constantes;
import org.labs.genesis.config.ProjectGenerationContext;
import org.labs.genesis.config.form.FormConfiguration;
import org.labs.genesis.config.tools.DockerConfiguration;
import org.labs.genesis.config.tools.GitConfiguration;
import org.labs.genesis.config.langage.*;
import org.labs.genesis.config.langage.generator.framework.APIGenerator;
import org.labs.genesis.config.langage.generator.framework.FrameworkMetadataProvider;
import org.labs.genesis.config.langage.generator.framework.GenesisGenerator;
import org.labs.genesis.config.langage.generator.indicator.CancelableProgressReporter;
import org.labs.genesis.config.langage.generator.indicator.NoOpProgressReporter;
import org.labs.genesis.config.langage.generator.indicator.ProgressReporter;
import org.labs.genesis.config.langage.generator.sync.builder.GenesisContextBuilder;
import org.labs.genesis.config.langage.generator.sync.models.GenesisContextModel;
import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.connexion.model.RelationParameter;
import org.labs.genesis.frontend.generator.ViewsGenerator;
import org.labs.genesis.connexion.Credentials;
import org.labs.genesis.connexion.Database;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.engine.GenesisTemplateEngine;
import org.labs.genesis.frontend.FrontendLanguage;
import org.labs.genesis.frontend.generator.FontendGenerator;
import org.labs.genesis.frontend.generator.FrontendFramework;
import org.labs.genesis.frontend.generator.IFrontendGenerator;
import org.labs.genesis.frontend.generator.IViewsGenerator;
import org.labs.genesis.frontend.generator.frameworkFrontend.FrameworkFrontendMetadataProvider;
import org.labs.genesis.frontend.generator.model.InterfaceLang;
import org.labs.utils.DockerUtils;
import org.labs.utils.FileUtils;
import org.labs.utils.GitUtils;
import org.labs.utils.StringUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.util.*;
import java.util.concurrent.CancellationException;
import java.util.stream.Collectors;

import static org.labs.genesis.config.ProjectGenerationContext.*;
import static org.labs.genesis.config.langage.generator.framework.FrameworkMetadataProvider.*;
import static org.labs.genesis.config.langage.generator.project.ProjectMetadataProvider.getInitialHashMap;
import static org.labs.genesis.config.langage.generator.project.ProjectMetadataProvider.getProjectFilesEditsHashMap;

public class ProjectGenerator {

    public static final Map<Integer, Project> projects;
    public static final Map<Integer, Database> databases;
    public static final Map<Integer, Language> languages;
    public static final Map<Integer, Framework> frameworks;
    public static final Map<Integer, LlmApiConfig> llmApiConfigs;
    public static final GenesisTemplateEngine engine;
    public static final Map<Integer, FrontendLanguage> frontendLanguage;
    public static final Map<Integer, FrontendFramework> frontendFrameworks;
    public static final Map<Integer, InterfaceLang> langs;
    public static final FormConfiguration formConfiguration;
    public static final Map<String, FilesEdit> dockerConfs;

    static {
        try {
            engine = new GenesisTemplateEngine();

            databases = Arrays.stream(FileUtils.fromJson(Database[].class, Constantes.DATABASE_JSON))
                    .collect(Collectors.toMap(Database::getId, database -> database));

            languages = Arrays.stream(FileUtils.fromJson(Language[].class, Constantes.LANGUAGE_JSON))
                    .collect(Collectors.toMap(Language::getId, language -> language));

            formConfiguration = FileUtils.fromJson(FormConfiguration.class, Constantes.FORM_CONFIGURATION_JSON);

            projects = Arrays.stream(FileUtils.fromYaml(Project[].class, Constantes.PROJECT_YAML))
                    .collect(Collectors.toMap(Project::getId, project -> project));

            dockerConfs = Arrays.stream(FileUtils.fromYaml(FilesEdit[].class, Constantes.DOCKER_CONF_YAML))
                    .collect(Collectors.toMap(FilesEdit::getFileName, dockerConf -> dockerConf));

            frameworks = Arrays.stream(FileUtils.fromYaml(Framework[].class, Constantes.FRAMEWORK_YAML))
                    .peek(framework -> {
                        try {
                            framework.setFrameworkSecurities();
                            framework.setFrameworkCaching();
                        } catch (IOException e) {
                            throw new RuntimeException("Error while initializing frameworkSecurities for Framework ID: " + framework.getId(), e);
                        }
                    })
                    .collect(Collectors.toMap(Framework::getId, framework -> framework));

            // Load MVC
            Map<Integer, FrameworkMVC> mvcFrameworks = Arrays.stream(FileUtils.fromYaml(FrameworkMVC[].class, Constantes.FRAMEWORK_MVC_YAML))
                    .peek(framework -> {
                        try {
                            framework.setFrameworkSecurities();
                            framework.setFrameworkCaching();
                            framework.setViewsTemplate();
                        }
                        catch (IOException e) { throw new RuntimeException("Error initializing frameworkMvc components for ID: " + framework.getId(), e); }
                    })
                    .collect(Collectors.toMap(Framework::getId, framework -> framework));

            // Ajouter tout dans la map principale
            frameworks.putAll(mvcFrameworks);

            llmApiConfigs = Arrays.stream(FileUtils.fromJson(LlmApiConfig[].class, Constantes.LLM_API_CONFIG_JSON))
                    .collect(Collectors.toMap(LlmApiConfig::getId, llmApiConfig -> llmApiConfig));

            frontendLanguage = Arrays.stream(FileUtils.fromJson(FrontendLanguage[].class, Constantes.FRONTEND_LANGUAGE_JSON))
                    .collect(Collectors.toMap(FrontendLanguage::getId, frontLang -> frontLang));

            langs = Arrays.stream(FileUtils.fromYaml(InterfaceLang[].class, Constantes.LANGS_YAML))
                    .collect(Collectors.toMap(InterfaceLang::getId, lang -> lang));

            frontendFrameworks = Arrays.stream(FileUtils.fromYaml(FrontendFramework[].class, Constantes.FRONTEND_FRAMEWORK_YAML))
                    .collect(Collectors.toMap(FrontendFramework::getId, frontFr -> frontFr));


        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public ProjectGenerator() {
    }

    public static void renderAndCopyFiles(List<Project.ProjectFiles> projectFiles, HashMap<String, Object> initializeHashMap) throws Exception {
        for (Project.ProjectFiles projectFile : projectFiles) {
            String sourceFilePath = projectFile.getSourcePath() + projectFile.getFileName();
            String destinationFilePathSimple = projectFile.getDestinationPath() + projectFile.getFileName();
            String destinationFilePath = engine.render(destinationFilePathSimple, initializeHashMap);

            System.out.println("Rendering and copying file:");
            System.out.println("Source: " + sourceFilePath);
            System.out.println("Rendered destination: " + destinationFilePath);
            System.out.println();
            FileUtils.copyFile(sourceFilePath, destinationFilePath, "");
        }
    }

    public static void initFrontendProjectFiles(ProjectGenerationContext context){
        FrontendFramework frontendFramework = context.getFrontendFramework();
        if ( !context.isGenerateFrontendSkeletons() || frontendFramework == null) {
            return;
        }
        String destinationFilePath = FrameworkFrontendMetadataProvider.getWebappFolder(context);
        String sourcePath = Constantes.FRONTEND_SKELLETTON_DIRECTORY + frontendFramework.getInitPath();
        try {
            FileUtils.copyDirectory(sourcePath,destinationFilePath);
        }
        catch (IOException e) {
            throw new RuntimeException("Error while initializing frontend project files: " + destinationFilePath, e);
        }
    }

    public static void renderAndCopyFolders(List<Project.ProjectFolders> projectFolders, HashMap<String, Object> initializeHashMap) throws Exception {
        if (projectFolders != null){
            for (Project.ProjectFolders projectFolder : projectFolders) {
                String sourceFolderPath = projectFolder.getSourcePath();
                String destinationFolderPath = engine.render(projectFolder.getDestinationPath() + projectFolder.getFolderName(), initializeHashMap);

                System.out.println("Rendering and copying folder:");
                System.out.println("Source folder: " + sourceFolderPath);
                System.out.println("Rendered destination folder: " + destinationFolderPath);

                FileUtils.copyDirectory(sourceFolderPath, destinationFolderPath);
            }
        }
    }
    public static void removeFilesEdits(List<FilesEdit> filesEdits, HashMap<String, Object> initializeHashMap) throws Exception {
        for (FilesEdit projectFile : filesEdits) {
            String destinationFilePath = engine.render(projectFile.getDestinationPath(), initializeHashMap);
            String fileName = engine.render(projectFile.getFileName(), initializeHashMap);
            String extension = projectFile.getExtension();
            FileUtils.deleteFile(destinationFilePath, fileName, extension);
        }
    }
    public static void renderFilesEdits(List<FilesEdit> filesEdits, HashMap<String, Object> initializeHashMap) throws Exception {
        for (FilesEdit projectFile : filesEdits) {
            String destinationFilePath = engine.render(projectFile.getDestinationPath(), initializeHashMap);
            String fileName = engine.render(projectFile.getFileName(), initializeHashMap);
            String content = engine.render(projectFile.getContent(), initializeHashMap);
            String extension = projectFile.getExtension();

            // ALT rendering for specific placeholders
            content = engine.simpleRenderAlt(content, Map.of("spring-cloud.version", "${spring-cloud.version}"));
            content = engine.simpleRenderAlt(content, Map.of("spring.application.name", "${spring.application.name}"));
            content = engine.simpleRenderAlt(content, Map.of("server.port", "${server.port}"));
            content = engine.simpleRenderAlt(content, Map.of("spring.datasource.url", "${spring.datasource.url}"));
            content = engine.simpleRenderAlt(content, Map.of("spring.datasource.url", "${spring.datasource.url}"));
            content = engine.simpleRenderAlt(content, Map.of("HOSTNAME", "${HOSTNAME}"));
            content = engine.simpleRenderAlt(content, Map.of("server.port", "${server.port}"));
            content = engine.simpleRenderAlt(content, Map.of("spring.cloud.client.ip-address", "${spring.cloud.client.ip-address}"));
            content = engine.simpleRenderAlt(content, Map.of("security.user.username:admin", "${security.user.username:admin}"));
            content = engine.simpleRenderAlt(content, Map.of("security.user.password:admin", "${security.user.password:admin}"));
            content = engine.simpleRenderAlt(content, Map.of("security.user.role:admin", "${security.user.role:USER}"));
            content = engine.simpleRenderAlt(content, Map.ofEntries(
                    Map.entry("SERVER_PORT", "${SERVER_PORT}"),
                    Map.entry("APP_PORT", "${APP_PORT}"),
                    Map.entry("PORT", "${PORT}"),
                    Map.entry("ASPNETCORE_URLS", "${ASPNETCORE_URLS}"),
                    Map.entry("SERVER_PORT:8080", "${SERVER_PORT:8080}"),
                    Map.entry("SPRING_PROFILES_ACTIVE:local", "${SPRING_PROFILES_ACTIVE:local}"),
                    Map.entry("LOGGING_LEVEL_ROOT:INFO", "${LOGGING_LEVEL_ROOT:INFO}"),
                    Map.entry("SPRING_DATASOURCE_URL", "${SPRING_DATASOURCE_URL}"),
                    Map.entry("SPRING_DATASOURCE_USERNAME", "${SPRING_DATASOURCE_USERNAME}"),
                    Map.entry("SPRING_DATASOURCE_PASSWORD", "${SPRING_DATASOURCE_PASSWORD}"),
                    Map.entry("ConnectionStrings__DefaultConnection", "${ConnectionStrings__DefaultConnection}"),
                    Map.entry("CORS_ALLOWED_ORIGINS:http://localhost:5173", "${CORS_ALLOWED_ORIGINS:http://localhost:5173}"),
                    Map.entry("EUREKA_SERVER_URL:http://localhost:8761/eureka/", "${EUREKA_SERVER_URL:http://localhost:8761/eureka/}"),
                    Map.entry("JWT_SECRET", "${JWT_SECRET}"),
                    Map.entry("JWT_EXPIRATION:36000", "${JWT_EXPIRATION:36000}"),
                    Map.entry("Jwt__SecretKey", "${Jwt__SecretKey}"),
                    Map.entry("OAUTH_GOOGLE_CLIENT_ID", "${OAUTH_GOOGLE_CLIENT_ID}"),
                    Map.entry("OAUTH_GOOGLE_CLIENT_SECRET", "${OAUTH_GOOGLE_CLIENT_SECRET}"),
                    Map.entry("GATEWAY_SECURITY_USERNAME:admin", "${GATEWAY_SECURITY_USERNAME:admin}"),
                    Map.entry("GATEWAY_SECURITY_PASSWORD", "${GATEWAY_SECURITY_PASSWORD}"),
                    Map.entry("GATEWAY_SECURITY_ROLE:USER", "${GATEWAY_SECURITY_ROLE:USER}"),
                    Map.entry("DATABASE_ENGINE", "${DATABASE_ENGINE}"),
                    Map.entry("DATABASE_NAME", "${DATABASE_NAME}"),
                    Map.entry("DATABASE_USER", "${DATABASE_USER}"),
                    Map.entry("DATABASE_PASSWORD", "${DATABASE_PASSWORD}"),
                    Map.entry("DATABASE_HOST", "${DATABASE_HOST}"),
                    Map.entry("DATABASE_PORT", "${DATABASE_PORT}"),
                    Map.entry("DJANGO_SECRET_KEY", "${DJANGO_SECRET_KEY}"),
                    Map.entry("DJANGO_DEBUG", "${DJANGO_DEBUG}"),
                    Map.entry("DJANGO_ALLOWED_HOSTS", "${DJANGO_ALLOWED_HOSTS}"),
                    Map.entry("REDIS_URL", "${REDIS_URL}"),
                    Map.entry("jwt.secret", "${jwt.secret}"),
                    Map.entry("jwt.expiration", "${jwt.expiration}"),
                    Map.entry("BACKEND_PORT", "${BACKEND_PORT}"),
                    Map.entry("FRONTEND_PORT", "${FRONTEND_PORT}")));

            System.out.println("\nEditing file:");
            System.out.println("Rendered destination path: " + destinationFilePath);
            System.out.println("Rendered file name: " + fileName);
            System.out.println("Extension: " + extension);

            FileUtils.createOrMergeFile((String)initializeHashMap.get("destinationFolder"),destinationFilePath, fileName, extension, content);
            System.out.println("File edited and created successfully: " + fileName + "\n");
        }
    }

    public static Framework findFrameworkById(int frameworkId) {
        Framework framework = ProjectGenerator.frameworks.get(frameworkId);
        if (frameworkId > 0 && framework == null) {
            throw new RuntimeException("Framework not found: " + frameworkId);
        }
        return framework;
    }

    public static FrontendFramework findFrontendFrameworkById(int frameworkId) {
        FrontendFramework framework = ProjectGenerator.frontendFrameworks.get(frameworkId);
        if (frameworkId > 0 && framework == null) {
            throw new RuntimeException("Frontend Framework not found: " + frameworkId);
        }
        return framework;
    }

    public static Project findProjectById(int projectId) {
        Project project = ProjectGenerator.projects.get(projectId);
        if (projectId > 0 && project == null) {
            throw new RuntimeException("Project not found: " + projectId);
        }
        return  project;
    }

    public static Language findLanguageById(int languageId) {
        Language language = ProjectGenerator.languages.get(languageId);
        if (languageId > 0 && language == null) {
            throw new RuntimeException("Language with id " + languageId + " not found.");
        }
        return language;
    }

    public static FrontendLanguage findFrontendLanguageById(int languageId) {
        FrontendLanguage language = ProjectGenerator.frontendLanguage.get(languageId);
        if (languageId > 0 && language == null) {
            throw new RuntimeException("Frontend Language with id " + languageId + " not found.");
        }
        return language;
    }

    public static Database findDatabaseById(int databaseId) {
        Database database = ProjectGenerator.databases.get(databaseId);
        if (databaseId > 0 && database == null) {
            throw new RuntimeException("Database not found: " + databaseId);
        }
        return database;
    }

    private void generateFrontendProjectFiles(ProjectGenerationContext context, List<TableMetadata> entities, ProgressReporter indicator) throws Exception {
        if (!context.isGenerateFrontendApp() || !context.isGenerateFrontendStructure()) {
            return;
        }
        FrontendFramework frontendFramework = context.getFrontendFramework();
        if (frontendFramework == null) {
            return;
        }
        HashMap<String, Object> finalRenderData = FrameworkFrontendMetadataProvider.getGlobalComponentsHashMap(entities, context);
        String securityType = (String) context.getFrameworkConfiguration().get("securityType");
        Optional<FrameworkSecurity> selectedSecurityOption = context.getFramework().getSelectedSecurityByName(securityType);
        indicator.setFraction(0.73);
        selectedSecurityOption.ifPresent(security -> {
            try {
                HashMap<String, Object> securityMap=FrameworkFrontendMetadataProvider. getHashMapForSecurity(securityType,context);
                finalRenderData.putAll(securityMap);
                if (frontendFramework.getAuthenticationFiles() != null) {
                    indicator.setText2("generating frontend authentication files");
                    renderFilesEdits(frontendFramework.getAuthenticationFiles(),finalRenderData);
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        indicator.setFraction(0.76);
        if (frontendFramework.getAdditionalFiles() != null) {
            indicator.setText2("generating frontend additional files");
            renderFilesEdits(frontendFramework.getAdditionalFiles(),finalRenderData);
        }
        indicator.setFraction(0.85);
        indicator.setText2("generating frontend ressources");
        IFrontendGenerator frontendGenerator = new FontendGenerator(ProjectGenerator.engine);
        frontendGenerator.generateRessources(context, entities);
    }

    private void generateViewsFiles (ProjectGenerationContext context, ViewsTemplate viewsTemplate) throws Exception {
        if (!context.isGenerateViewsTemplates()){
            return;
        }
        HashMap<String, Object> initializeHashMap = getInitialHashMap(
                context.getDestinationFolder(),
                context.getProjectName(),
                context.getGroupLink()
        );

        FrameworkMVC frameworkMVC = (FrameworkMVC) context.getFramework();
        HashMap<String, Object> frontendHashMap = FrameworkFrontendMetadataProvider.getLayoutHashMap(frameworkMVC.getFrontendLayout());
        frontendHashMap.putAll(FrameworkMetadataProvider.getGeneralViewHashMap(frameworkMVC));

        frontendHashMap.putAll(initializeHashMap);
        frontendHashMap.put("isMvcProject", frameworkMVC.getId() == Constantes.DOTNET_MVC_ID);

        renderAndCopyFolders(frameworkMVC.getView().getTemplateEngineFolders(), frontendHashMap);
        renderAndCopyFiles(viewsTemplate.getTemplateFiles(), frontendHashMap);
        renderFilesEdits(viewsTemplate.getTemplateFilesEdits(), frontendHashMap);
        renderFilesEdits(frameworkMVC.getView().getTemplateEngineFilesEdits(), frontendHashMap);
    }

    protected void generateProjectFiles(ProjectGenerationContext context, List<TableMetadata> entities, ProgressReporter indicator) throws Exception {
        if (!context.isGenerateProjectStructure()){
            return;
        }

        boolean hasPoint = entities != null
                && entities.stream()
                .filter(entity -> entity.getColumns() != null)
                .flatMap(entity -> Arrays.stream(entity.getColumns()))
                .anyMatch(ColumnMetadata::isGeographic);

        HashMap<String, Object> initializeHashMap = getInitialHashMap(
                context.getDestinationFolder(),
                context.getProjectName(),
                context.getGroupLink()
        );
        System.out.println("Generating PROJECT FILESSS 1");

        HashMap<String, Object> projectFilesEditsHashMap = getProjectFilesEditsHashMap(
                context.getDestinationFolder(),
                context.getProjectName(),
                context.getGroupLink(),
                context.getProjectPort(),
                context.getDatabase(),
                context.getCredentials(),
                context.getLanguage(),
                context.getProjectDescription(),
                context.getLanguageConfiguration(),
                context.getFramework(),
                context.getFrameworkConfiguration(),
                hasPoint
        );
        System.out.println("Generating PROJECT FILESSS 2");

        if (hasPoint && context.getFramework() != null && context.getFramework().getConditionalFiles() != null) {
            FilesEdit serializer = context.getFramework().getConditionalFiles().stream()
                    .filter(file -> "PointSerializer".equals(file.getFileType()))
                    .findFirst()
                    .orElse(null);
            FilesEdit deserializer = context.getFramework().getConditionalFiles().stream()
                    .filter(file -> "PointDeserializer".equals(file.getFileType()))
                    .findFirst()
                    .orElse(null);

            if (serializer != null && serializer.getDestinationPath() != null) {
                addFile(projectFilesEditsHashMap, serializer, serializer.getDestinationPath());
            }
            if (deserializer != null && deserializer.getDestinationPath() != null) {
                addFile(projectFilesEditsHashMap, deserializer, deserializer.getDestinationPath());
            }
        }

        boolean useDocker = context != null && context.getDockerConfiguration() != null ? context.getDockerConfiguration().isUseDocker() : false;
        if (context.getFramework().getUseDB()) {
            if (context.getFramework().getModelDao() != null) {
                var mapDaoGlobal = getHashMapDaoGlobal(context.getFramework(), entities, context.getProjectName(), useDocker);
                projectFilesEditsHashMap.putAll(mapDaoGlobal);
            } else {
                // For frameworks without ModelDao (like Django), still generate entitiesImports and entitiesAll
                var entitiesMetadata = FrameworkMetadataProvider.generateEntitiesImportsAndAll(entities);
                projectFilesEditsHashMap.putAll(entitiesMetadata);
                // Add entities list for template loops (e.g., {{#each entities}})
                List<String> entityNames = new ArrayList<>();
                for (TableMetadata entity : entities) {
                    entityNames.add(entity.getClassName());
                }
                projectFilesEditsHashMap.put("entities", entityNames);
            }
        }
        System.out.println("Generating PROJECT FILESSS 3");

        List<FilesEdit> projectFilesEdits;

        if (context.getFramework() instanceof FrameworkMVC mvcFramework) {
            List<String> excludeFilesEdits = mvcFramework.getExcludeProjectFilesEdits();
            projectFilesEdits = context.getProject().getProjectFilesEdits().stream()
                    .filter(file -> !excludeFilesEdits.contains(file.getFileType()))
                    .toList();
            if (mvcFramework.getProjectBranding().hasFavicon() ||
                    mvcFramework.getProjectBranding().useFaviconLink() ||
                    mvcFramework.getProjectBranding().hasLogo() ||
                    mvcFramework.getProjectBranding().useLogoLink()) {
                projectFilesEditsHashMap.putAll(FrameworkFrontendMetadataProvider.getBrandingHashMap(mvcFramework.getProjectBranding()));
            }
        } else {
            projectFilesEdits = new ArrayList<>(context.getProject().getProjectFilesEdits());
        }

        indicator.setText2("renderinng project files");
        indicator.setFraction(0.62);
        renderAndCopyFiles(context.getProject().getProjectFiles(), projectFilesEditsHashMap);
        indicator.setFraction(0.64);
        renderAndCopyFolders(context.getProject().getProjectFolders(), initializeHashMap);
        indicator.setFraction(0.65);
        indicator.setText2("generation project files");
        renderFilesEdits(projectFilesEdits, projectFilesEditsHashMap);
        indicator.setFraction(0.67);
        indicator.setText2("generation framework additional files");
        renderFilesEdits(context.getFramework().getAdditionalFiles(), projectFilesEditsHashMap);

        String securityType = (String) context.getFrameworkConfiguration().get("securityType");
        System.out.println(securityType + " SECURITYYY");

        indicator.setFraction(0.68);
        if (securityType != null && !securityType.isBlank()) {
            Optional<FrameworkSecurity> selectedSecurityOption = context.getFramework()
                    .getFrameworkSecurities()
                    .stream()
                    .filter(fs -> fs.getName().equalsIgnoreCase(securityType))
                    .findFirst();

            selectedSecurityOption.ifPresent(security -> {
                try {
                    indicator.setText2("generating framework security files");
                    renderFilesEdits(security.getSecurityFiles(), projectFilesEditsHashMap);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
        }
        indicator.setFraction(0.69);
        String cacheProvider = (String) context.getFrameworkConfiguration().get("cacheProvider");
        Optional<FrameworkCaching> selectedCacheProviderOption = context.getFramework().getSelectedCacheProviderByName(cacheProvider);

        selectedCacheProviderOption.ifPresent(frameworkCaching -> {
            try {
                indicator.setText2("generating framework caching files");
                renderFilesEdits(frameworkCaching.getConfigFiles(), projectFilesEditsHashMap);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        indicator.setFraction(0.7);
    }

    /** L'environnement Python contient des chemins absolus : le créer à l'emplacement définitif du projet. */
    protected void setupPythonEnvironment(ProjectGenerationContext context, ProgressReporter indicator) {
        // Post-setup for Django: create venv and install requirements
        try {
            if (context.getFramework().getCoreFramework().equalsIgnoreCase("Django")) {
                indicator.setText2("generating django virtual environnement");
                // Vérifier si l'utilisateur a choisi de créer le venv
                Map<String, Object> frameworkConfig = context.getFrameworkConfiguration();
                boolean createVenv = true; // Par défaut, créer le venv si l'option n'est pas spécifiée
                if (frameworkConfig != null && frameworkConfig.containsKey("createVenv")) {
                    Object createVenvValue = frameworkConfig.get("createVenv");
                    if (createVenvValue instanceof Boolean) {
                        createVenv = (Boolean) createVenvValue;
                    } else if (createVenvValue instanceof String) {
                        createVenv = Boolean.parseBoolean((String) createVenvValue);
                    }
                }

                if (createVenv) {
                    String projectPath = engine.simpleRender(context.getDestinationFolder() + "/" + context.getProjectName(),
                            Map.of("projectName", context.getProjectName()));
                    setupDjangoEnvironment(projectPath);
                } else {
                    System.out.println("ℹ️  Création du venv ignorée (option désactivée par l'utilisateur)");
                }
            }
        } catch (Exception e) {
            System.err.println("   ⚠️  Post-setup Django échoué: " + e.getMessage());
        }
    }

    private static void addFile(HashMap<String, Object> projectFilesEditsHashMap, FilesEdit serializer, String destinationPath) throws Exception {
        if(serializer != null) {
            String serializerDestination = engine.simpleRender(destinationPath, projectFilesEditsHashMap);
            String serializerContent = serializer.getContent() == null ? "" : serializer.getContent();
            Path serializerTarget = Paths.get(serializerDestination, serializer.getFileName() + "." + serializer.getExtension());
            FileUtils.createFileStructure(serializerDestination);
            Files.writeString(serializerTarget, engine.render(serializerContent, projectFilesEditsHashMap));
        }
    }

    /**
     * Configure a Python virtual environment and installs requirements for Django projects
     */
    private void setupDjangoEnvironment(String projectPath) throws Exception {
        System.out.println("🐍 Configuration de l'environnement Django...");
        File projectDir = new File(projectPath);
        if (!projectDir.exists()) {
            System.out.println("   ⚠️  Dossier projet introuvable: " + projectPath);
            return;
        }

        // 1) Create venv
        if (!createVirtualEnvironment(projectPath)) {
            System.out.println("   ⚠️  Impossible de créer le venv. Étape ignorée.");
            return;
        }

        // 2) Ensure manage.py is executable
        File manage = new File(projectPath + "/manage.py");
        if (manage.exists()) {
            try { manage.setExecutable(true); } catch (Exception ignored) {}
        }

        // 3) Install requirements using venv pip
        File pipFile = new File(projectPath + "/venv/bin/pip");
        if (!pipFile.exists()) {
            System.out.println("   ⚠️  pip introuvable dans le venv, installation des deps ignorée.");
            return;
        }

        File requirements = new File(projectPath + "/requirements.txt");
        if (!requirements.exists()) {
            System.out.println("   ℹ️  Aucun requirements.txt trouvé, rien à installer.");
            return;
        }

        System.out.println("   📦 Installation des dépendances à partir de requirements.txt...");
        ProcessBuilder pipInstall = new ProcessBuilder(pipFile.getAbsolutePath(), "install", "-r", "requirements.txt");
        pipInstall.directory(projectDir);
        pipInstall.redirectErrorStream(true);
        Process p = pipInstall.start();
        try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(p.getInputStream()))) {
            String line;
            while ((line = r.readLine()) != null) {
                System.out.println("   " + line);
            }
        }
        int code = p.waitFor();
        if (code == 0) {
            System.out.println("   ✅ Dépendances installées avec succès");
        } else {
            System.out.println("   ⚠️  pip install a retourné le code: " + code);
        }
    }

    public void generateFrontendComponents(ProjectGenerationContext context,
                                           IFrontendGenerator frontendGenerator,
                                           TableMetadata tableMetadata,
                                           boolean generateComponentOnly) throws Exception {
         // Create missing Webapp folder
        String webappFolder = FrameworkFrontendMetadataProvider.getWebappFolder(context);
        FileUtils.createDirectory(webappFolder);

        Database database=context.getDatabase();
        FrontendLanguage frontendLanguage=context.getFrontendLanguage();
        FrontendFramework frontendFramework=context.getFrontendFramework();
        if (frontendLanguage == null || frontendFramework == null) {
            return;
        }
        String projectName=context.getProjectName();
        String securityType = (String) context.getFrameworkConfiguration().get("securityType");

        tableMetadata.setColumnsFrontendTypes(frontendLanguage, database);
        if (context.getFrontendGenerationOptions() != null && context.getFrontendGenerationOptions().contains(ProjectGenerationContext.FRONTEND_COMPONENT)) {
            frontendGenerator.generateComponent(securityType,database,frontendLanguage,frontendFramework,tableMetadata,webappFolder, projectName, generateComponentOnly, context.getFormConfiguration());
        }

        if (context.getFrontendGenerationOptions() != null && context.getFrontendGenerationOptions().contains(ProjectGenerationContext.FRONTEND_COMPONENT_SERVICE)) {
            frontendGenerator.generateService(securityType, database, frontendLanguage, frontendFramework, tableMetadata, webappFolder, projectName, generateComponentOnly, context.getFormConfiguration());
        }

        if (context.getFrontendGenerationOptions() != null && context.getFrontendGenerationOptions().contains(ProjectGenerationContext.FRONTEND_COMPONENT_MODEL)) {
            frontendGenerator.generateModel(securityType, database, frontendLanguage, frontendFramework, tableMetadata, webappFolder, projectName, generateComponentOnly, context.getFormConfiguration());
        }

        HashMap<String, Object> tableHashMapData = FrameworkFrontendMetadataProvider.getHashMapIntermediaire(
            tableMetadata, webappFolder, projectName, context.getFormConfiguration());
        if (tableMetadata.getIsParent()){
            renderFilesEdits(frontendFramework.getMereFiles(),tableHashMapData);
        }
        if (tableMetadata.getIsChild()){
            renderFilesEdits(frontendFramework.getFilleFiles(),tableHashMapData);
        }
    }

    public void generateViewsComponents (ProjectGenerationContext context,
                                         IViewsGenerator viewsGenerator,
                                         TableMetadata tableMetadata,
                                         boolean generateComponentOnly) throws Exception {

        String renderedDestinationFolder = engine.simpleRender(context.getDestinationFolder(), Map.of("projectName", context.getProjectName()));
        System.out.println("Generating views components for project: " + context.getProjectName() + " at rendered destination: " + renderedDestinationFolder);
        System.out.println("The entity: " + tableMetadata.getTableName() + "\n");

        // S'assurer que le répertoire de destination existe
        FileUtils.createDirectory(renderedDestinationFolder);

        FrameworkMVC framework = (FrameworkMVC) context.getFramework();
        Language language = context.getLanguage();

        // Ensure a default ViewsTemplate for Django (Template 2) when none provided (works for plugin too)
        if (framework instanceof FrameworkMVC && context.getViewsTemplate() == null) {
            FrameworkMVC mvc = (FrameworkMVC) framework;
            try {
                // Prefer a robust ID check
                if (framework.getId() == org.labs.genesis.config.Constantes.Django_ID) {
                    mvc.setViewsTemplate();
                    ViewsTemplate vt = mvc.findViewsTemplateById(2);
                    if (vt != null) {
                        context.setViewsTemplate(vt);
                    }
                }
            } catch (Exception ignored) { }
        }
        String projectName = context.getProjectName();
        Map<String, Object> frameworkOptions = context.getFrameworkConfiguration();
        ViewsTemplate viewsTemplate = context.getViewsTemplate();
        String groupLink = context.getGroupLink();

        viewsGenerator.generateViews(framework,
                frameworkOptions,
                language,
                viewsTemplate,
                tableMetadata,
                context.getDestinationFolder(),
                projectName,
                groupLink
        );

        System.out.println("Views components generation completed for project: " + projectName);
    }

    public void generateBackendComponents(ProjectGenerationContext context,
                                          GenesisGenerator genesisGenerator,
                                          TableMetadata tableMetadata,
                                          boolean generateComponentOnly) throws Exception {

        // Liste des tables Django par défaut à exclure
        Set<String> djangoDefaultTables = Set.of(
            "auth_group", "auth_group_permissions", "auth_permission",
            "auth_user", "auth_user_groups", "auth_user_user_permissions",
            "django_admin_log", "django_content_type", "django_migrations",
            "django_session", "authgroup", "authgrouppermission", "authpermission",
            "authuser", "authusergroup", "authuseruserpermission",
            "djangoadminlog", "djangocontenttype", "djangomigration", "djangosession"
        );

        // Exclure les tables Django par défaut
        if (djangoDefaultTables.contains(tableMetadata.getTableName().toLowerCase())) {
            System.out.println("Skipping Django default table: " + tableMetadata.getTableName());
            return;
        }

        String renderedDestinationFolder = engine.simpleRender(context.getDestinationFolder(), Map.of("projectName", context.getProjectName()));
        System.out.println("Generating backend components for project: " + context.getProjectName() + " at rendered destination: " + renderedDestinationFolder);
        System.out.println("The entity: " + tableMetadata.getTableName() + "\n");

        // S'assurer que le répertoire de destination existe
        FileUtils.createDirectory(renderedDestinationFolder);

        List<String> generationOptions = context.getGenerationOptions();
        Framework framework = context.getFramework();
        Language language = context.getLanguage();
        String projectName = context.getProjectName();
        String groupLink = context.getGroupLink();
        Map<String, Object> frameworkOptions = context.getFrameworkConfiguration();

        if (generationOptions.contains(COMPONENT_MODEL) && framework.getModel().getToGenerate()) {
            System.out.println("Generating " + COMPONENT_MODEL + " component...");
            genesisGenerator.generateModel(framework, frameworkOptions, language, tableMetadata, renderedDestinationFolder, projectName, groupLink, generateComponentOnly);
        }

        if (generationOptions.contains(COMPONENT_DAO) && framework.getModelDao() != null && framework.getModelDao().getToGenerate()) {
            System.out.println("Generating " + COMPONENT_DAO + " component..." + tableMetadata.getClassName());
            genesisGenerator.generateDao(framework, frameworkOptions, language, tableMetadata, renderedDestinationFolder, projectName, groupLink, generateComponentOnly);
        }

        if (generationOptions.contains(COMPONENT_SERVICE) && framework.getService() != null && framework.getService().getToGenerate()) {
            System.out.println("Generating " + COMPONENT_SERVICE + " component...");
            genesisGenerator.generateService(framework, frameworkOptions, language, tableMetadata, renderedDestinationFolder, projectName, groupLink, generateComponentOnly);
        }

        if (generationOptions.contains(COMPONENT_CONTROLLER) && framework.getController() != null && framework.getController().getToGenerate()) {
            System.out.println("Generating " + COMPONENT_CONTROLLER + " component...");
            genesisGenerator.generateController(framework, frameworkOptions, language, tableMetadata, renderedDestinationFolder, projectName, groupLink, generateComponentOnly);
        }

        HashMap<String, Object> tableHashMapData = FrameworkMetadataProvider.getHashMapIntermediaire(
            language, tableMetadata, framework, frameworkOptions, renderedDestinationFolder, projectName, groupLink,
            context.getFormConfiguration());
        if (tableMetadata.getIsParent()){
            renderFilesEdits(framework.getMereFiles(),tableHashMapData);
        }
        if (tableMetadata.getIsChild()){
            renderFilesEdits(framework.getFilleFiles(),tableHashMapData);
        }

        System.out.println("Backend component generation completed for project: " + projectName);
    }

    public void generateProject(ProjectGenerationContext context) throws Exception {
        generateProject(context, new NoOpProgressReporter());
    }

    public void initGit(String path, boolean isCreateRemote, String repoName, String userName, String token, boolean isPrivate) throws Exception {
        initLocalGit(path, repoName, userName);
        if(isCreateRemote) {
            pushToGitHub(path, repoName, userName, token, isPrivate);
        }
    }

    private void initLocalGit(String path, String repoName, String userName) throws Exception {
        GitUtils.gitInit(path);
        GitUtils.gitAdd(path);
        GitUtils.gitSetMainBranch(path);
        GitUtils.gitCommit(path, "chore: Initialize project setup");

        if(repoName != null && !repoName.isBlank() && userName != null && !userName.isBlank()) {
            GitUtils.gitRemote(path, userName, repoName);
        }
    }

    private void pushToGitHub(String path, String repoName, String userName, String token, boolean isPrivate) throws Exception {
        GitUtils.createRemoteRepo(token, repoName, isPrivate);
        GitUtils.gitPush(path, userName, token);
    }

    public void initGit(ProjectGenerationContext context) throws Exception {
        initLocalGit(context);
        pushToGitHub(context);
    }

    protected void initLocalGit(ProjectGenerationContext context) throws Exception {
        GitConfiguration config = context.getGitConfiguration();
        if(!config.isUseGit()) return;

        Framework framework = context.getFramework();
        FrontendFramework frontendFramework = context.getFrontendFramework();
        if (framework == null) return;

        Map<String, Object> variables = Map.of("projectName", context.getProjectName(), "destinationFolder", context.getDestinationFolder());

        String projectPath = engine.simpleRender(context.getDestinationFolder(), variables);
        String backendPath = projectPath + "/" + StringUtils.majStart(context.getProjectName());
        String frontendPath = FrameworkFrontendMetadataProvider.getWebappFolder(context);

        FilesEdit backendGitIgnoreFile = GitUtils.get(framework.getConditionalFiles(), ".gitignore");

        GitUtils.generateGitIgnoreIfNeeded(backendGitIgnoreFile, backendPath);
        if(context.isGenerateFrontendApp()) {
            if (frontendFramework == null) return;
            FilesEdit frontendGitIgnoreFile = GitUtils.get(frontendFramework.getConditionalFiles(), ".gitignore");
            GitUtils.generateGitIgnoreIfNeeded(frontendGitIgnoreFile, frontendPath);
        }

        if(config.isSeparateRepositories()) {
            initLocalGit(backendPath, config.getBackendRepositoryName(), config.getGithubUsername());
            if(context.isGenerateFrontendApp()) {
                initLocalGit(frontendPath, config.getFrontendRepositoryName(), config.getGithubUsername());
            }
        } else {
            initLocalGit(projectPath, config.getRepositoryName(), config.getGithubUsername());
        }
    }

    protected void pushToGitHub(ProjectGenerationContext context) throws Exception {
        GitConfiguration config = context.getGitConfiguration();
        if(!config.isUseGit() || !config.isCreateRemoteRepository() || context.getFramework() == null) return;
        if(context.isGenerateFrontendApp() && context.getFrontendFramework() == null) return;

        String projectPath = context.getDestinationFolder();
        String userName = config.getGithubUsername();
        String token = config.getGithubToken();
        boolean isPrivate = config.isRepositoryPrivate();
        if(config.isSeparateRepositories()) {
            String backendPath = projectPath + "/" + StringUtils.majStart(context.getProjectName());
            pushToGitHub(backendPath, config.getBackendRepositoryName(), userName, token, isPrivate);
            if(context.isGenerateFrontendApp()) {
                pushToGitHub(FrameworkFrontendMetadataProvider.getWebappFolder(context), config.getFrontendRepositoryName(), userName, token, isPrivate);
            }
        } else {
            pushToGitHub(projectPath, config.getRepositoryName(), userName, token, isPrivate);
        }
    }

    public void addDockerConfiguration(ProjectGenerationContext context) throws Exception {
        DockerConfiguration config = context.getDockerConfiguration();
        if(!config.isUseDocker()) return;

        Framework framework = context.getFramework();
        FrontendFramework frontendFramework = context.getFrontendFramework();
        if (framework == null) return;

        Map<String, Object> variables = DockerUtils.getVariables(context, config, framework, frontendFramework, engine);

        String projectPath = engine.simpleRender(context.getDestinationFolder(), variables);
        String backendPath = projectPath + "/" + StringUtils.majStart(context.getProjectName());
        String frontendPath = FrameworkFrontendMetadataProvider.getWebappFolder(context);

        FilesEdit dockerCompose = dockerConfs.get("docker-compose");
        String dockerComposeContent = engine.render(dockerCompose.getContent(), variables);
        dockerComposeContent = engine.simpleRenderAlt(dockerComposeContent,
                Map.of("BACKEND_PORT", "${BACKEND_PORT}", "FRONTEND_PORT", "${FRONTEND_PORT}"));
        Path dockerComposePath = Paths.get(projectPath,
                dockerCompose.getFileName() + "." + dockerCompose.getExtension());
        Files.writeString(dockerComposePath, dockerComposeContent);

        FilesEdit backendDockerFile = GitUtils.get(
                framework.getConditionalFiles(), "DockerFile");
        String backendDockerFileContent = engine.render(
                backendDockerFile != null ? backendDockerFile.getContent() : "", variables);
        Path backendDockerFilePath = Paths.get(backendPath, backendDockerFile != null ? backendDockerFile.getFileName() : "");
        Files.writeString(backendDockerFilePath, backendDockerFileContent);

        if(context.isGenerateFrontendApp()) {
            if(frontendFramework == null) return;
            FilesEdit frontendDockerFile = GitUtils.get(
                    frontendFramework.getConditionalFiles(), "DockerFile");
            String frontendDockerFileContent = engine.render(
                    frontendDockerFile != null ? frontendDockerFile.getContent() : "", variables);
            Path frontendDockerFilePath = Paths.get(
                    frontendPath, frontendDockerFile.getFileName());
            Files.writeString(frontendDockerFilePath, frontendDockerFileContent);
        }
    }

    public void generateProject(ProjectGenerationContext context, ProgressReporter indicator) throws Exception {
        if (!context.isGenerateProjectStructure()) {
            generateInPlace(context, indicator);
            return;
        }
        List<String> warnings = generateProjects(List.of(context), indicator);
        if (!warnings.isEmpty()) {
            throw new IOException(String.join("\n", warnings));
        }
    }

    /**
     * Crée des projets complets, tous ou aucun : une erreur ou une annulation laisse la destination intacte.
     *
     * @return les étapes qui ont échoué une fois les projets créés, comme l'envoi vers GitHub
     */
    public List<String> generateProjects(List<ProjectGenerationContext> contexts, ProgressReporter indicator) throws Exception {
        requireAvailableDestinations(contexts);
        try (GenerationTransaction transaction = new GenerationTransaction()) {
            ProgressReporter cancelable = new CancelableProgressReporter(indicator, transaction::isInterrupted);
            for (ProjectGenerationContext context : contexts) {
                generateInStaging(context, transaction, cancelable);
            }
            cancelable.setText2("publishing projects");
            transaction.publish();
        } catch (Exception e) {
            if (indicator.isCanceled()) {
                throw (CancellationException) new CancellationException("Génération annulée.").initCause(e);
            }
            throw e;
        }

        List<String> warnings = new ArrayList<>();
        for (ProjectGenerationContext context : contexts) {
            setupPythonEnvironment(context, indicator);
            try {
                pushToGitHub(context);
            } catch (Exception e) {
                warnings.add("Le projet « " + context.getProjectName() + " » a été créé, mais l'envoi vers GitHub a échoué : " + e.getMessage());
            }
        }
        return warnings;
    }

    private static void requireAvailableDestinations(List<ProjectGenerationContext> contexts) throws IOException {
        Set<Path> targets = new HashSet<>();
        for (ProjectGenerationContext context : contexts) {
            Path target = Paths.get(context.getDestinationFolder()).toAbsolutePath().normalize();
            GenerationTransaction.requireAvailable(target);
            if (!targets.add(target)) {
                throw new IOException("Deux projets ont la même destination : « " + target + " ».");
            }
        }
    }

    private void generateInStaging(ProjectGenerationContext context, GenerationTransaction transaction, ProgressReporter indicator) throws Exception {
        String location = context.getDestinationParentFolder();
        context.setDestinationFolder(transaction.stagingFor(Paths.get(location)).toString());
        try {
            generateLocally(context, indicator);
        } finally {
            context.setDestinationFolder(location);
        }
    }

    /** Écrit directement dans la destination, pour compléter un projet existant. */
    protected void generateInPlace(ProjectGenerationContext context, ProgressReporter indicator) throws Exception {
        generateLocally(context, indicator);
        pushToGitHub(context);
    }

    private void generateLocally(ProjectGenerationContext context, ProgressReporter indicator) throws Exception {
        if (context.isGenerateProjectStructure()) {
            generateFullProject(context, indicator);
            generateGenesisfile(context, indicator);
        } else {
            generateComponentsOnly(context, indicator);
        }
        EnvironmentConfigurationGenerator.generate(context);
        initLocalGit(context);
        addDockerConfiguration(context);
    }
    private  void generateFullBackendProject(ProjectGenerationContext context, List<TableMetadata> entities, boolean generateComponentOnly, ProgressReporter indicator) throws Exception {
        GenesisGenerator genesisGenerator = new APIGenerator(ProjectGenerator.engine);
        indicator.setProgress(0.4,"Generating backend components");
        int i = 0;
        for (TableMetadata tableMetadata : entities) {
            indicator.setText2("Generating files for entity: " + tableMetadata.getTableName());
            if (i == entities.size() - 1) {
                indicator.setFraction(0.45);
            }
            generateBackendComponents(
                    context,
                    genesisGenerator,
                    tableMetadata,
                    generateComponentOnly
            );
            i++;
        }
    }
    private  void generateFullFrontendProject(ProjectGenerationContext context, List<TableMetadata> entities, ProgressReporter indicator) throws Exception {
        if (!context.isGenerateFrontendApp()) { return; }
        IFrontendGenerator frontendGenerator = new FontendGenerator(ProjectGenerator.engine);
        initFrontendProjectFiles(context);
        indicator.setProgress(0.5,"Generating frontend components");
        int i=0;
        for (TableMetadata tableMetadata : entities) {
            indicator.setText2("Generating files for entity: " + tableMetadata.getTableName());
            if (i == entities.size() - 1) {
                indicator.setFraction(0.55);
            }
            generateFrontendComponents(
                    context,
                    frontendGenerator,
                    tableMetadata,
                    false
            );
            i++;
        }
    }
    private void generateFullViewsComponents(ProjectGenerationContext context, List<TableMetadata> allEntities) throws Exception {
        IViewsGenerator viewsGenerator = new ViewsGenerator(ProjectGenerator.engine);
        FrameworkMVC framework = (FrameworkMVC) context.getFramework();
        Language language = context.getLanguage();

        Map<String, Object> frameworkOptions = context.getFrameworkConfiguration();
        ViewsTemplate viewsTemplate = context.getViewsTemplate();
        String groupLink = context.getGroupLink();


        viewsGenerator.generateMainLayout(framework, frameworkOptions, language, viewsTemplate, allEntities.toArray(new TableMetadata[0]), context.getDestinationFolder(), context.getProjectName(), groupLink);
        viewsGenerator.generateErrorPage(framework, frameworkOptions, language, viewsTemplate, allEntities.toArray(new TableMetadata[0]), context.getDestinationFolder(), context.getProjectName(), groupLink);
        viewsGenerator.generateResources(framework, frameworkOptions, language, viewsTemplate, allEntities.toArray(new TableMetadata[0]), context.getDestinationFolder(), context.getProjectName(), groupLink);
        for (TableMetadata tableMetadata : allEntities) {
            generateViewsComponents(
                    context,
                    viewsGenerator,
                    tableMetadata,
                    false
            );
        }
    }
    protected void generateFullProject(ProjectGenerationContext context, ProgressReporter indicator) throws Exception {
        indicator.setProgress(0.1,"Checking generation settings...");
        Database database = context.getDatabase();
        Framework framework = context.getFramework();
        Credentials credentials = context.getCredentials();
        useRealSidAndDriverType(database,credentials);
        Connection connection = context.getConnection();

        if (framework.getUseDB()) {
            // Mode script SQL : connection=null mais tables déjà construites dans le contexte.
            // Les gardes isEmpty() dans generateFullProjectComponents évitent tout appel DB.
            boolean isScriptMode = connection == null
                    && context.getSqlScript() != null
                    && !context.getSqlScript().isBlank();

            Connection connex = isScriptMode ? null : database.getConnection(credentials);
            try (Connection c = (connection != null) ? connection : connex) {
                List<TableMetadata> allEntities = generateFullProjectComponents(context, c, false, indicator);
                generateFullProjectStrucutres(context, allEntities, indicator);
            } catch (Exception e) {
                e.printStackTrace();
                throw new RuntimeException("\nError in generateFullProject : \n" + e, e);
            }
        } else {
            generateProjectFiles(context, null,indicator);
        }
    }

    public List<TableMetadata> generateFullProjectComponents(ProjectGenerationContext context, Connection connex, boolean generateComponentOnly, ProgressReporter indicator) throws Exception {
        indicator.setProgress(0.2,"Fetching data from database...");
        if (connex != null) {
            if (context.getEntityTables() == null || context.getEntityTables().isEmpty()) {
                indicator.setText2("Fetching tables");
                context.setEntityTables(connex);
            }
            if (context.getViewTables() == null || context.getViewTables().isEmpty()) {
                indicator.setText("Fetching views");
                context.setViewTables(connex);
            }
        } else {
            if (context.getEntityTables() == null) {
                context.setEntityTables(new ArrayList<>());
            }
            if (context.getViewTables() == null) {
                context.setViewTables(new ArrayList<>());
            }
        }
        indicator.setText2("Build all entities table");
        indicator.setFraction(0.25);
        List<TableMetadata> allEntities = context.getAllTables();
        generateFullProjectComponents(context, allEntities, generateComponentOnly, indicator);
        return allEntities;
    }
    public void generateFullProjectComponents(ProjectGenerationContext context, List<TableMetadata> allEntities, boolean generateComponentOnly, ProgressReporter indicator) throws Exception {
        indicator.setProgress(0.3,"Setup relation parameters");
        context.applyTableRelations();
        indicator.setFraction(0.35);
        generateFullBackendProject(context, allEntities, generateComponentOnly, indicator);
        if (context.getFramework() instanceof FrameworkMVC) {
            generateFullViewsComponents(context, allEntities);
        } else {
            generateFullFrontendProject(context, allEntities, indicator);
        }
    }
    public void generateFullProjectStrucutres(ProjectGenerationContext context, List<TableMetadata> allEntities, ProgressReporter indicator) throws Exception {
        indicator.setProgress(0.6, "Generating project structures");
        if (allEntities == null || allEntities.isEmpty()) {
            allEntities = context.getAllTables();
        }
        generateProjectFiles(context, allEntities, indicator);
        if (context.getFramework() instanceof FrameworkMVC) {
            ViewsTemplate viewsTemplate = context.getViewsTemplate();
            generateViewsFiles(context, viewsTemplate);
        } else {
            generateFrontendProjectFiles(context, allEntities, indicator);
        }
    }
    protected void useRealSidAndDriverType(Database database,Credentials credentials)
    {
        if (credentials == null) {
            return;
        }
        if(credentials.getSID()!=null)
        {
            database.setSid(credentials.getSID());
        }
        if(credentials.getDriverType()!=null)
        {
            database.setDriverType(credentials.getDriverType());
        }
    }

    private boolean createVirtualEnvironment(String projectPath) {
        try {
            System.out.println("🐍 Création d'un nouvel environnement virtuel Python...");

            // Supprimer l'ancien venv s'il existe
            File oldVenv = new File(projectPath + "/venv");
            if (oldVenv.exists()) {
                System.out.println("   🗑️  Suppression de l'ancien environnement virtuel...");
                FileUtils.deleteDirectory(oldVenv);
            }

            // Créer un nouvel environnement virtuel
            ProcessBuilder venvBuilder = new ProcessBuilder("python3", "-m", "venv", "venv");
            venvBuilder.directory(new File(projectPath));
            venvBuilder.redirectErrorStream(true);

            Process venvProcess = venvBuilder.start();

            // Lire la sortie
            java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(venvProcess.getInputStream())
            );

            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println("   " + line);
            }

            int exitCode = venvProcess.waitFor();

            if (exitCode == 0) {
                System.out.println("   ✅ Environnement virtuel créé avec succès");

                // Donner les permissions d'exécution
                File venvPython = new File(projectPath + "/venv/bin/python");
                if (venvPython.exists()) {
                    venvPython.setExecutable(true);
                    File venvDir = new File(projectPath + "/venv/bin");
                    File[] pythonFiles = venvDir.listFiles((dir, name) -> name.startsWith("python"));
                    if (pythonFiles != null) {
                        for (File pythonFile : pythonFiles) {
                            pythonFile.setExecutable(true);
                        }
                    }
                    System.out.println("   ✅ Permissions d'exécution accordées");
                }

                return true;
            } else {
                System.err.println("   ❌ Erreur lors de la création de l'environnement virtuel (code: " + exitCode + ")");
                return false;
            }

        } catch (Exception e) {
            System.err.println("   ❌ Erreur lors de la création de l'environnement virtuel: " + e.getMessage());
            return false;
        }
    }

    private List<TableMetadata> generateComponentsOnly(ProjectGenerationContext context, ProgressReporter indicator) {
        Database database = context.getDatabase();
        Framework framework = context.getFramework();
        Credentials credentials = context.getCredentials();
        Connection connection = context.getConnection();
        List<TableMetadata> allEntities = new ArrayList<>();
        if (framework.getUseDB()) {
            try (Connection connex = (connection != null) ? connection : database.getConnection(credentials)) {
                allEntities = generateFullProjectComponents(context, connex, true, indicator);
            } catch (Exception e) {
                throw new RuntimeException("\nError in generateComponentsOnly : \n" + e);
            }
        }
        return allEntities;
    }

    public GenesisContextModel generateGenesisfile(ProjectGenerationContext context, ProgressReporter indicator) throws Exception {
        indicator.setProgress(0.9, "Finalisation generation","generating genesis file context");
        GenesisContextBuilder contextBuilder = new GenesisContextBuilder();
        return contextBuilder.generateGenesisfile(context);
    }
}
