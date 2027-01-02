package dashboard;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.labs.genesis.config.Constantes;
import org.labs.genesis.config.ProjectGenerationContext;
import org.labs.genesis.config.langage.FrameworkMVC;
import org.labs.genesis.config.langage.ViewsTemplate;
import org.labs.genesis.config.langage.generator.indicator.IntellijGenerationProcess;
import org.labs.genesis.config.langage.generator.indicator.NoOpProgressReporter;
import org.labs.genesis.config.langage.generator.project.ProjectGenerator;
import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.dashboard.model.DashboardConfiguration;
import org.labs.genesis.dashboard.model.DashboardDataSource;
import org.labs.genesis.dashboard.model.DashboardField;
import org.labs.genesis.dashboard.model.DashboardPage;
import org.labs.genesis.dashboard.model.DashboardVisualization;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardFieldRole;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardSourceType;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardVisualizationType;
import org.labs.genesis.frontend.generator.model.FrontendLayout;
import org.labs.genesis.frontend.generator.model.ProjectBranding;
import org.labs.utils.FileUtils;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.*;

class DashboardProjectGeneratorCapabilityTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void emitsDashboardAssetsForCompatibleConfiguredMvcGeneration() throws Exception {
        ProjectGenerationContext enabled = context(temporaryDirectory.resolve("enabled"), true);
        generateViews(enabled, false);
        generateDashboardFiles(enabled);

        List<Path> enabledFiles = regularFiles(temporaryDirectory.resolve("enabled"));
        assertContains(enabledFiles, "/services/DashboardService.java");
        assertContains(enabledFiles, "/controllers/DashboardController.java");
        assertContains(enabledFiles, "/static/js/dashboard.js");
        assertContains(enabledFiles, "/templates/dashboard/index.html");
        String layout = readBySuffix(enabledFiles, "/templates/layout/base.html");
        assertTrue(layout.contains("dashboard"), "Dashboard navigation link should be rendered");
        String controller = readBySuffix(enabledFiles, "/controllers/DashboardController.java");
        assertTrue(controller.contains("@RequestMapping(\"/dashboard\")"));
        assertAll(
                () -> assertTrue(layout.contains("chart.umd.min.js")),
                () -> assertTrue(layout.contains("/js/dashboard.js"))
        );
        assertEquals(1, occurrences(layout, "chart.umd.min.js"));
        assertEquals(1, occurrences(layout, "/js/dashboard.js"));
        assertCrudViewsRemain(enabledFiles);
    }

    @Test
    void invalidExternalJsonFilterIsRejectedBeforeAnyFileWrite() throws Exception {
        Path destination = temporaryDirectory.resolve("invalid-external-json");
        Files.createDirectories(destination);

        String json = """
                {
                  "enabled": true,
                  "pages": [{
                    "id": "overview",
                    "title": "Overview",
                    "visualizations": [{
                      "id": "date-filter",
                      "title": "Date filter",
                      "type": "TABLE",
                      "dataSource": {"name": "vente", "type": "TABLE"},
                      "fields": [{"key": "dateVente", "columnName": "date_vente", "role": "COLUMN"}],
                      "queryOptions": {"filters": [{
                        "columnName": "date_vente",
                        "operator": "=",
                        "value": "2026-02-30",
                        "relationToPrevious": "AND"
                      }]}
                    }]
                  }]
                }
                """;
        DashboardConfiguration external = new ObjectMapper().readValue(json, DashboardConfiguration.class);

        TableMetadata vente = new TableMetadata();
        vente.setTableName("vente");
        vente.setTableReference(new org.labs.genesis.connexion.model.ForeignKeyMetadata.TableReference(
                "issue-test", "public", "vente"));
        ColumnMetadata dateVente = new ColumnMetadata();
        dateVente.setName("dateVente");
        dateVente.setReferencedColumn("date_vente");
        dateVente.setJdbcDataType(java.sql.Types.TIMESTAMP);
        dateVente.setJdbcTypeName("TIMESTAMP");
        vente.setColumns(new ColumnMetadata[]{dateVente});

        ProjectGenerationContext context = new ProjectGenerationContext();
        context.setDestinationFolder(destination.toString());
        context.setProjectName("InvalidExternalJson");
        context.setDashboardConfiguration(external);
        context.setEntityTables(List.of(vente));

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> ProjectGenerator.validateDashboardConfigurationBeforeWrite(context)
        );
        assertTrue(error.getMessage().contains("2026-02-30"));
        assertEquals(List.of(), regularFiles(destination));
    }

    @Test
    void omitsDashboardArtifactsForComponentOnlyIgnoredAndIncompatibleGeneration() throws Exception {
        ProjectGenerationContext componentOnly = context(temporaryDirectory.resolve("component-only"), true);
        generateViews(componentOnly, true);
        List<Path> componentOnlyFiles = regularFiles(temporaryDirectory.resolve("component-only"));
        assertNoDashboardArtifacts(componentOnlyFiles);
        assertCrudViewsRemain(componentOnlyFiles);

        ProjectGenerationContext ignored = context(temporaryDirectory.resolve("ignored"), false);
        generateViews(ignored, false);
        generateDashboardFiles(ignored);
        List<Path> ignoredFiles = regularFiles(temporaryDirectory.resolve("ignored"));
        assertNoDashboardArtifacts(ignoredFiles);
        assertCrudViewsRemain(ignoredFiles);

        ProjectGenerationContext legacyIncompatible = context(
                temporaryDirectory.resolve("legacy-incompatible"), true);
        FrameworkMVC mvc = (FrameworkMVC) legacyIncompatible.getFramework();
        mvc.setDashboardFiles(mvc.getDashboardFiles().stream()
                .filter(file -> !"DashboardJavascript".equals(file.getFileType()))
                .toList());
        generateViews(legacyIncompatible, false);
        generateDashboardFiles(legacyIncompatible);
        List<Path> incompatibleFiles = regularFiles(temporaryDirectory.resolve("legacy-incompatible"));
        assertNoDashboardArtifacts(incompatibleFiles);
        assertCrudViewsRemain(incompatibleFiles);
    }

    private static ProjectGenerationContext context(Path root, boolean dashboardEnabled) throws Exception {
        FrameworkMVC framework = loadFramework(Constantes.Spring_MVC_ID);
        ProjectGenerationContext context = new ProjectGenerationContext();
        context.setFramework(framework);
        context.setViewsTemplate(template(framework));
        context.setGenerationProcess(new IntellijGenerationProcess());
        context.setGenerateViewsTemplates(true);
        context.setGenerateProjectStructure(true);
        context.setDestinationFolder(root.toString());
        context.setProjectName("Sample");
        context.setGroupLink("test");
        context.setLanguage(ProjectGenerator.languages.get(Constantes.Java_ID));
        context.setFrameworkConfiguration(new HashMap<>(Map.of("securityType", "", "enableAuth", false)));
        framework.setFrontendLayout(new FrontendLayout());
        framework.setProjectBranding(new ProjectBranding());

        TableMetadata table = new TableMetadata();
        table.setDatabase(ProjectGenerator.databases.get(Constantes.PostgreSQL_ID));
        table.setTableName("orders");
        table.setClassName("Order");
        table.setIsView(false);
        ColumnMetadata id = new ColumnMetadata();
        id.setName("id");
        id.setReferencedColumn("id");
        id.setNumeric(true);
        id.setType("INTEGER");
        id.setColumnType("INTEGER");
        id.setPrimary(true);
        table.setColumns(new ColumnMetadata[]{id});
        table.setPrimaryColumn(id);
        context.setEntityTables(new ArrayList<>(List.of(table)));

        DashboardConfiguration configuration = new DashboardConfiguration();
        configuration.setEnabled(dashboardEnabled);
        if (dashboardEnabled) {
            DashboardPage page = new DashboardPage();
            page.setId("overview");
            page.setTitle("Overview");
            DashboardVisualization visualization = new DashboardVisualization();
            visualization.setId("orders");
            visualization.setTitle("Orders");
            visualization.setType(DashboardVisualizationType.TABLE);
            visualization.setDataSource(new DashboardDataSource("orders", DashboardSourceType.TABLE));
            visualization.getFields().add(new DashboardField("id", "orders.id", DashboardFieldRole.COLUMN));
            page.getVisualizations().add(visualization);
            configuration.getPages().add(page);
        }
        context.setDashboardConfiguration(configuration);
        return context;
    }

    private static FrameworkMVC loadFramework(int id) throws Exception {
        FrameworkMVC framework = Arrays.stream(FileUtils.fromYaml(
                        FrameworkMVC[].class, Constantes.FRAMEWORK_MVC_YAML))
                .filter(candidate -> candidate.getId() == id)
                .findFirst().orElseThrow();
        framework.setFrameworkSecurities();
        framework.setFrameworkCaching();
        framework.setViewsTemplate();
        return framework;
    }

    private static ViewsTemplate template(FrameworkMVC framework) {
        return framework.getViewsTemplate().stream()
                .filter(candidate -> candidate.getId() == 1)
                .findFirst().orElseThrow();
    }

    private static void generateViews(ProjectGenerationContext context, boolean componentOnly) throws Exception {
        Method method = ProjectGenerator.class.getDeclaredMethod(
                "generateFullViewsComponents", ProjectGenerationContext.class, List.class, boolean.class);
        method.setAccessible(true);
        method.invoke(new ProjectGenerator(), context, context.getAllTables(), componentOnly);
    }

    private static void generateDashboardFiles(ProjectGenerationContext context) throws Exception {
        Method method = ProjectGenerator.class.getDeclaredMethod(
                "generateDashboardFiles", ProjectGenerationContext.class, FrameworkMVC.class,
                List.class, HashMap.class,
                org.labs.genesis.config.langage.generator.indicator.ProgressReporter.class);
        method.setAccessible(true);
        method.invoke(new ProjectGenerator(), context, context.getFramework(), context.getAllTables(),
                new HashMap<>(Map.of(
                        "destinationFolder", context.getDestinationFolder(),
                        "projectName", context.getProjectName(),
                        "groupLink", context.getGroupLink(),
                        "groupLinkPath", context.getGroupLink().replace('.', '/'))),
                new NoOpProgressReporter());
    }

    private static List<Path> regularFiles(Path root) throws Exception {
        if (!Files.exists(root)) {
            return List.of();
        }
        try (Stream<Path> paths = Files.walk(root)) {
            return paths.filter(Files::isRegularFile).toList();
        }
    }

    private static void assertContains(List<Path> files, String suffix) {
        assertTrue(files.stream().anyMatch(path -> normalize(path).endsWith(suffix)),
                "Expected generated file ending in " + suffix + ", got " + files);
    }

    private static String readBySuffix(List<Path> files, String suffix) throws Exception {
        Path path = files.stream()
                .filter(candidate -> normalize(candidate).endsWith(suffix))
                .findFirst().orElseThrow(() -> new AssertionError("Missing generated file " + suffix));
        return Files.readString(path);
    }

    private static void assertNoDashboardArtifacts(List<Path> files) throws Exception {
        assertNoDashboardFiles(files);
        String layout = readBySuffix(files, "/templates/layout/base.html");
        assertFalse(layout.contains("dashboard"));
        assertFalse(layout.contains("chart.umd.min.js"));
        assertFalse(layout.contains("/js/dashboard.js"));
    }

    private static void assertNoDashboardFiles(List<Path> files) {
        assertFalse(files.stream().anyMatch(path -> path.getFileName().toString().equals("DashboardService.java")));
        assertFalse(files.stream().anyMatch(path -> path.getFileName().toString().equals("DashboardController.java")));
        assertFalse(files.stream().anyMatch(path -> path.getFileName().toString().equals("dashboard.js")));
        assertFalse(files.stream().anyMatch(path -> normalize(path).endsWith("/templates/dashboard/index.html")));
    }

    private static void assertCrudViewsRemain(List<Path> files) {
        assertContains(files, "/templates/order/list.html");
        assertContains(files, "/templates/order/view.html");
    }

    private static String normalize(Path path) {
        return path.toString().replace('\\', '/');
    }

    private static int occurrences(String value, String fragment) {
        return (value.length() - value.replace(fragment, "").length()) / fragment.length();
    }
}
