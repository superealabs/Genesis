package dashboard;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.labs.genesis.config.Constantes;
import org.labs.genesis.config.langage.FilesEdit;
import org.labs.genesis.config.langage.FrameworkMVC;
import org.labs.genesis.config.langage.Language;
import org.labs.genesis.config.langage.ViewsTemplate;
import org.labs.genesis.config.langage.generator.project.ProjectGenerator;
import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.dashboard.generation.model.DashboardGenerationModel;
import org.labs.genesis.dashboard.generation.model.DashboardPageGenerationModel;
import org.labs.genesis.dashboard.generation.model.DashboardVisualizationGenerationModel;
import org.labs.genesis.dashboard.model.DashboardDataSource;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardFieldRole;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardSourceType;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardVisualizationType;
import org.labs.genesis.dashboard.query.DashboardQueryPlan;
import org.labs.genesis.dashboard.query.DashboardQuerySelection;
import org.labs.genesis.dashboard.query.DashboardSelectionAliases;
import org.labs.genesis.dashboard.technology.springmvc.metadata.SpringMvcDashboardMetadataProvider;
import org.labs.genesis.engine.GenesisTemplateEngine;
import org.labs.genesis.frontend.generator.ViewsGenerator;
import org.labs.genesis.frontend.generator.model.FrontendLayout;
import org.labs.genesis.frontend.generator.model.ProjectBranding;
import org.labs.utils.FileUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "GENESIS_TEST_POSTGRES_URL", matches = ".+")
class DashboardQueryStatusTest {
    private static final String BOOT_VERSION = "3.3.6";

    @TempDir
    Path temporaryDirectory;

    private Connection connection;
    private String schema;

    @Test
    void generatedServiceSeparatesStatusesRollsBackFailuresAndTimesOutOnIssue5() throws Exception {
        String url = System.getenv("GENESIS_TEST_POSTGRES_URL");
        assertTrue(url.matches("jdbc:postgresql:.*/genesis_pr323_validation(?:\\?.*)?"),
                "Dashboard status integration tests may only connect to genesis_pr323_validation");
        connection = DriverManager.getConnection(url, System.getenv("GENESIS_TEST_POSTGRES_USER"),
                System.getenv("GENESIS_TEST_POSTGRES_PASSWORD"));
        assertEquals("genesis_pr323_validation", connection.getCatalog());
        schema = "genesis_issue285_" + UUID.randomUUID().toString().replace("-", "");
        createFixture();

        Path project = temporaryDirectory.resolve("DashboardStatusProbe");
        Map<String, Object> metadata = createGeneratedArtifacts(project);
        writeSpringBootProject(project);

        Path log = temporaryDirectory.resolve("maven-status-test.log");
        Path resultsPath = temporaryDirectory.resolve("controller-results.json");
        Process process = new ProcessBuilder("mvn", "-o", "-B", "-Dstyle.color=never",
                "-Ddashboard.status.results=" + resultsPath,
                "-f", project.resolve("pom.xml").toString(), "test")
                .directory(project.toFile())
                .redirectErrorStream(true)
                .redirectOutput(log.toFile())
                .start();
        assertTrue(process.waitFor(Duration.ofMinutes(3).toSeconds(), TimeUnit.SECONDS),
                "Generated Dashboard status integration test timed out");
        String output = Files.readString(log, StandardCharsets.UTF_8);
        assertTrue(output.contains("Started DashboardStatusIntegrationTest"), output);
        assertTrue(output.contains("Tests run: 1, Failures: 0, Errors: 0"), output);
        assertEquals(0, process.exitValue(), output);
        assertEquals(8, ((List<?>) metadata.get("dashboardQueries")).size());
        Map<?, ?> results = new com.fasterxml.jackson.databind.ObjectMapper()
                .readValue(resultsPath.toFile(), Map.class);
        Path page = generatedFile(project.getParent(), "index.html");
        Path browserPage = populateGeneratedPage(page, project, results);
        inspectGeneratedPageWithoutLeaks(browserPage);
        Map<String, Object> dom = runInHeadlessChrome(browserPage);
        assertEquals("SUCCESS", dom.get("successBeforeStatus"));
        assertEquals(List.of("42"), dom.get("successBeforeCells"));
        assertEquals("EMPTY", dom.get("emptyStatus"));
        assertEquals(Boolean.TRUE, dom.get("emptyEmptyVisible"));
        assertEquals("Aucune donnée disponible", dom.get("emptyEmptyText"));
        assertEquals("ERROR", dom.get("sqlErrorStatus"));
        assertEquals(Boolean.TRUE, dom.get("sqlErrorErrorVisible"));
        assertEquals("Impossible de charger les données.", dom.get("sqlErrorErrorText"));
        assertEquals(((Map<?, ?>) results.get("sqlError")).get("correlationId"), dom.get("sqlErrorCorrelation"));
        assertEquals("ERROR", dom.get("timeoutStatus"));
        assertEquals(Boolean.TRUE, dom.get("timeoutErrorVisible"));
        assertEquals("Le délai de chargement a été dépassé.", dom.get("timeoutTimeoutText"));
        assertEquals(((Map<?, ?>) results.get("timeout")).get("correlationId"), dom.get("timeoutCorrelation"));
        assertEquals("SUCCESS", dom.get("successAfterTimeoutStatus"));
        assertEquals(List.of("42"), dom.get("successAfterTimeoutCells"));
        assertEquals("SUCCESS", dom.get("nullValueStatus"));
        assertEquals(List.of("-"), dom.get("nullValueCells"));
        assertEquals("SUCCESS", dom.get("zeroCountStatus"));
        assertEquals(List.of("0"), dom.get("zeroCountCells"));
    }

    @AfterEach
    void cleanUp() throws Exception {
        if (connection != null) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
            } finally {
                connection.close();
            }
        }
    }

    private void createFixture() throws Exception {
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE SCHEMA \"" + schema + "\"");
            statement.execute("CREATE TABLE \"" + schema + "\".status_fixture (id integer primary key)");
            statement.execute("INSERT INTO \"" + schema + "\".status_fixture VALUES (42), (1)");
        }
    }

    private Map<String, Object> createGeneratedArtifacts(Path project) throws Exception {
        List<String> ids = List.of(
                "successBefore", "empty", "sqlError", "successAfterSqlError",
                "timeout", "successAfterTimeout", "nullValue", "zeroCount");
        List<DashboardVisualizationGenerationModel> visualizations = new ArrayList<>();
        for (String id : ids) {
            DashboardQueryPlan plan = new DashboardQueryPlan();
            plan.setDatabaseId(Constantes.PostgreSQL_ID);
            plan.setSource(new DashboardDataSource("status_fixture", DashboardSourceType.TABLE));
            DashboardQuerySelection selection = new DashboardQuerySelection();
            selection.setKey("value");
            selection.setColumnName("status_fixture.id");
            selection.setRole(DashboardFieldRole.COLUMN);
            plan.getSelections().add(selection);
            DashboardSelectionAliases.assign(plan);
            DashboardVisualizationGenerationModel visualization = new DashboardVisualizationGenerationModel();
            visualization.setId(id);
            visualization.setTitle(id);
            visualization.setType(DashboardVisualizationType.TABLE);
            visualization.setQueryPlan(plan);
            visualizations.add(visualization);
        }

        DashboardGenerationModel generation = new DashboardGenerationModel();
        DashboardPageGenerationModel page = new DashboardPageGenerationModel();
        page.setId("status");
        page.setTitle("Query status");
        page.setVisualizations(visualizations);
        generation.setPages(List.of(page));

        Map<String, Object> metadata = SpringMvcDashboardMetadataProvider.getDashboardHashMap(generation);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> queries = (List<Map<String, Object>>) metadata.get("dashboardQueries");
        Map<String, String> sqlById = Map.of(
                "successBefore", "SELECT id AS \"value\" FROM status_fixture WHERE id = 42",
                "empty", "SELECT id AS \"value\" FROM status_fixture WHERE id = 999",
                "sqlError", "SELECT nonexistent_285_column AS \"value\" FROM status_fixture",
                "successAfterSqlError", "SELECT id AS \"value\" FROM status_fixture WHERE id = 1",
                "timeout", "SELECT pg_sleep(15) AS \"value\"",
                "successAfterTimeout", "SELECT id AS \"value\" FROM status_fixture WHERE id = 42",
                "nullValue", "SELECT NULL::text AS \"value\"",
                "zeroCount", "SELECT COUNT(*) AS \"value\" FROM status_fixture WHERE id < 0");
        for (Map<String, Object> query : queries) {
            String sql = sqlById.get(String.valueOf(query.get("id")));
            query.put("sql", sql);
            query.put("sqlJava", javaStringLiteral(sql));
            query.put("aliasesJava", "java.util.Arrays.asList(\"value\")");
            query.put("parametersJava", "java.util.Arrays.asList()");
            query.put("limitJava", "null");
        }

        HashMap<String, Object> templateData = new HashMap<>(metadata);
        templateData.put("destinationFolder", project.getParent().toString());
        templateData.put("projectName", "StatusFixture");
        templateData.put("groupLink", "test");
        templateData.put("groupLinkPath", "test");
        templateData.put("databaseType", "PostgreSQL");

        FrameworkMVC framework = Stream.of(FileUtils.fromYaml(
                        FrameworkMVC[].class, Constantes.FRAMEWORK_MVC_YAML))
                .flatMap(Stream::of)
                .filter(item -> item.getId() == Constantes.Spring_MVC_ID)
                .findFirst().orElseThrow();
        List<FilesEdit> generatedTemplates = framework.getDashboardFiles().stream()
                .filter(file -> List.of("DashboardService", "DashboardController", "DashboardJavascript")
                        .contains(file.getFileType()))
                .toList();
        ProjectGenerator.renderFilesEdits(generatedTemplates, templateData);

        Path generatedService = generatedFile(project.getParent(), "DashboardService.java");
        Path generatedController = generatedFile(project.getParent(), "DashboardController.java");
        Path generatedJavascript = generatedFile(project.getParent(), "dashboard.js");
        assertTrue(Files.readString(generatedService).contains("TransactionTemplate"));
        assertTrue(Files.readString(generatedController).contains("DashboardResult"));
        assertTrue(Files.readString(generatedJavascript).contains("function showDashboardError"));

        framework.setFrameworkSecurities();
        framework.setFrameworkCaching();
        framework.setViewsTemplate();
        framework.setFrontendLayout(new FrontendLayout());
        framework.setProjectBranding(new ProjectBranding());
        ViewsTemplate viewTemplate = framework.getViewsTemplate().stream()
                .filter(template -> "DashboardViewTemplate".equals(template.getDashboardTemplate()))
                .findFirst().orElseThrow();
        Language language = Stream.of(FileUtils.fromJson(Language[].class, Constantes.LANGUAGE_JSON))
                .flatMap(Stream::of)
                .filter(item -> item.getId() == Constantes.Java_ID)
                .findFirst().orElseThrow();
        TableMetadata source = new TableMetadata();
        source.setTableName("status_fixture");
        source.setClassName("StatusFixture");
        source.setColumns(new ColumnMetadata[0]);
        source.setIsView(false);
        Map<String, Object> frameworkOptions = new HashMap<>();
        frameworkOptions.put("dashboardEnabled", true);
        frameworkOptions.put("enableAuth", false);
        frameworkOptions.put("cacheProvider", "");
        frameworkOptions.put("pageScripts", "<script th:src=\"@{/js/dashboard.js}\"></script>");
        new ViewsGenerator(new GenesisTemplateEngine()).generateDashboardView(
                framework, frameworkOptions, language, viewTemplate, metadata,
                new TableMetadata[]{source}, project.getParent().toString(), "StatusFixture", "test");

        Files.createDirectories(project.resolve("src/main/resources/static/i18n"));
        for (String locale : List.of("en", "fr")) {
            Path sourceTranslation = Path.of("src/main/resources/data_genesis/templates/Template 1/assets/i18n/"
                    + locale + ".json");
            Files.copy(sourceTranslation,
                    project.resolve("src/main/resources/static/i18n/" + locale + ".json"));
        }
        return metadata;
    }

    private static Path generatedFile(Path root, String filename) throws IOException {
        try (Stream<Path> paths = Files.walk(root)) {
            return paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().equals(filename))
                    .findFirst().orElseThrow();
        }
    }

    private Path populateGeneratedPage(Path generatedHtml, Path project, Map<?, ?> results) throws Exception {
        String html = Files.readString(generatedHtml);
        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        Pattern pattern = Pattern.compile(
                "(?s)(<script type=\"application/json\"\\s+id=\"dashboard-data-([^\"]+)\"[^>]*>).*?(</script>)");
        Matcher matcher = pattern.matcher(html);
        StringBuffer populated = new StringBuffer();
        while (matcher.find()) {
            Object result = results.get(matcher.group(2));
            assertNotNull(result, "Controller did not return " + matcher.group(2));
            matcher.appendReplacement(populated, Matcher.quoteReplacement(
                    matcher.group(1) + mapper.writeValueAsString(result) + matcher.group(3)));
        }
        matcher.appendTail(populated);

        String javascript = Files.readString(project.resolve("src/main/resources/static/js/dashboard.js"));
        String inlineScript = "<script>" + javascript + "</script>";
        String rendered = populated.toString()
                .replaceAll("(?is)<script\\s+src=\"https://[^\"]+\"\\s*></script>", "");
        if (rendered.contains("<script th:src=\"@{/js/dashboard.js}\"></script>")) {
            rendered = rendered.replace("<script th:src=\"@{/js/dashboard.js}\"></script>", inlineScript);
        } else if (rendered.contains("</body>")) {
            rendered = rendered.replace("</body>", inlineScript + "</body>");
        } else {
            rendered = rendered + inlineScript;
        }
        assertTrue(rendered.contains(inlineScript), "Rendered page must use generated dashboard.js");
        Path page = temporaryDirectory.resolve("generated-dashboard-status.html");
        Files.writeString(page, rendered);
        return page;
    }

    private void inspectGeneratedPageWithoutLeaks(Path page) throws IOException {
        String html = Files.readString(page);
        for (String secret : List.of("nonexistent_285_column", "SELECT pg_sleep", "PSQLException",
                "SQLException", "jdbc:postgresql", "postgres", "stackTrace")) {
            assertFalse(html.contains(secret), "Technical exception details leaked into HTML: " + secret);
        }
    }

    private Map<String, Object> runInHeadlessChrome(Path htmlPath) throws Exception {
        Path playwrightModule = findPlaywrightModule();
        String chromePath = System.getenv().getOrDefault("CHROME_BIN", "/usr/bin/google-chrome");
        assertTrue(Files.isExecutable(Path.of(chromePath)), "Headless Chrome executable is missing");
        String script = """
                const { chromium } = require(process.env.PLAYWRIGHT_MODULE);
                (async () => {
                    const browser = await chromium.launch({
                        executablePath: process.env.CHROME_BIN,
                        headless: true,
                        args: ["--no-sandbox", "--disable-dev-shm-usage"]
                    });
                    const page = await browser.newPage();
                    const errors = [];
                    page.on("pageerror", error => errors.push(error.message));
                    await page.goto("file://" + process.argv[1]);
                    await page.waitForTimeout(150);
                    const dom = await page.evaluate(() => {
                        const widget = id => document.querySelector('[data-dashboard-id="' + id + '"]');
                        const result = {};
                        for (const id of ["successBefore", "empty", "sqlError", "successAfterSqlError",
                                "timeout", "successAfterTimeout", "nullValue", "zeroCount"]) {
                            const root = widget(id);
                            result[id + "Status"] = root.dataset.dashboardStatus;
                            result[id + "Cells"] = Array.from(root.querySelectorAll("tbody td"))
                                .map(cell => cell.textContent.trim());
                            result[id + "EmptyVisible"] = !root.querySelector("[data-dashboard-empty]").hidden;
                            result[id + "ErrorVisible"] = !root.querySelector("[data-dashboard-error]").hidden;
                            result[id + "EmptyText"] = root.querySelector("[data-dashboard-empty]").textContent.trim();
                            result[id + "ErrorText"] = root.querySelector("[data-dashboard-error-message]").textContent.trim();
                            result[id + "TimeoutText"] = root.querySelector("[data-dashboard-timeout-message]").textContent.trim();
                            result[id + "Correlation"] = root.querySelector("[data-dashboard-correlation-id]").textContent.trim();
                        }
                        return result;
                    });
                    console.log(JSON.stringify({dom, errors}));
                    await browser.close();
                })().catch(error => { console.error(error); process.exit(1); });
                """;
        ProcessBuilder builder = new ProcessBuilder("node", "-e", script, htmlPath.toAbsolutePath().toString());
        builder.redirectErrorStream(true);
        builder.environment().put("PLAYWRIGHT_MODULE", playwrightModule.toString());
        builder.environment().put("CHROME_BIN", chromePath);
        Process process = builder.start();
        assertTrue(process.waitFor(45, TimeUnit.SECONDS), "Headless Chromium validation timed out");
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, process.exitValue(), output);
        String json = output.lines().filter(line -> line.startsWith("{")).reduce((first, second) -> second)
                .orElseThrow(() -> new AssertionError("Browser did not return DOM evidence: " + output));
        Map<?, ?> evidence = new com.fasterxml.jackson.databind.ObjectMapper().readValue(json, Map.class);
        assertTrue(((List<?>) evidence.get("errors")).isEmpty(), output);
        @SuppressWarnings("unchecked")
        Map<String, Object> dom = (Map<String, Object>) evidence.get("dom");
        return dom;
    }

    private Path findPlaywrightModule() throws IOException {
        Path npmCache = Path.of(System.getProperty("user.home"), ".npm", "_npx");
        assertTrue(Files.isDirectory(npmCache), "Playwright npm cache is unavailable");
        try (Stream<Path> paths = Files.walk(npmCache, 6)) {
            return paths.filter(path -> path.getFileName().toString().equals("package.json"))
                    .filter(path -> path.getParent().getFileName().toString().equals("playwright"))
                    .findFirst().map(Path::getParent)
                    .orElseThrow(() -> new AssertionError("Playwright package is unavailable in the npm cache"));
        }
    }

    private void writeSpringBootProject(Path project) throws IOException {
        Files.createDirectories(project.resolve("src/main/java/test/statusfixture"));
        Files.createDirectories(project.resolve("src/main/java/test/statusfixture/services"));
        Files.createDirectories(project.resolve("src/main/java/test/statusfixture/controllers"));
        Files.createDirectories(project.resolve("src/main/resources/static/js"));
        Files.createDirectories(project.resolve("src/test/java/test/statusfixture"));
        Files.createDirectories(project.resolve("src/test/resources"));
        Files.copy(generatedFile(project.getParent(), "DashboardService.java"),
                project.resolve("src/main/java/test/statusfixture/services/DashboardService.java"));
        Files.copy(generatedFile(project.getParent(), "DashboardController.java"),
                project.resolve("src/main/java/test/statusfixture/controllers/DashboardController.java"));
        Files.copy(generatedFile(project.getParent(), "dashboard.js"),
                project.resolve("src/main/resources/static/js/dashboard.js"));
        Files.writeString(project.resolve("pom.xml"), """
                <project xmlns="http://maven.apache.org/POM/4.0.0">
                  <modelVersion>4.0.0</modelVersion>
                  <parent>
                    <groupId>org.springframework.boot</groupId>
                    <artifactId>spring-boot-starter-parent</artifactId>
                    <version>%s</version><relativePath/>
                  </parent>
                  <groupId>test</groupId><artifactId>dashboard-status</artifactId><version>1.0</version>
                  <properties><java.version>21</java.version></properties>
                  <dependencies>
                    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-data-jpa</artifactId></dependency>
                    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-web</artifactId></dependency>
                    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-thymeleaf</artifactId></dependency>
                    <dependency><groupId>org.postgresql</groupId><artifactId>postgresql</artifactId><version>42.7.3</version></dependency>
                    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-test</artifactId><scope>test</scope></dependency>
                  </dependencies>
                </project>
                """.formatted(BOOT_VERSION));
        String schemaProperty = (System.getenv("GENESIS_TEST_POSTGRES_URL").contains("?") ? "&" : "?")
                + "currentSchema=" + schema;
        Files.writeString(project.resolve("src/test/resources/application.properties"), """
                spring.datasource.url=%s%s
                spring.datasource.username=%s
                spring.datasource.password=%s
                spring.jpa.hibernate.ddl-auto=none
                spring.jpa.open-in-view=false
                """.formatted(System.getenv("GENESIS_TEST_POSTGRES_URL"), schemaProperty,
                System.getenv("GENESIS_TEST_POSTGRES_USER"), System.getenv("GENESIS_TEST_POSTGRES_PASSWORD")));
        Files.writeString(project.resolve("src/test/java/test/statusfixture/StatusProbeApplication.java"), """
                package test.statusfixture;
                @org.springframework.boot.SpringBootConfiguration
                @org.springframework.boot.autoconfigure.EnableAutoConfiguration
                @org.springframework.context.annotation.ComponentScan("test.statusfixture")
                public class StatusProbeApplication { }
                """);
        Files.writeString(project.resolve("src/test/java/test/statusfixture/DashboardStatusIntegrationTest.java"),
                generatedIntegrationAssertions());
    }

    private static String generatedIntegrationAssertions() {
        return """
                package test.statusfixture;
                import ch.qos.logback.classic.Logger;
                import ch.qos.logback.classic.spi.ILoggingEvent;
                import ch.qos.logback.core.read.ListAppender;
                import com.fasterxml.jackson.databind.ObjectMapper;
                import org.junit.jupiter.api.Test;
                import org.springframework.beans.factory.annotation.Autowired;
                import org.springframework.boot.test.context.SpringBootTest;
                import org.springframework.ui.ExtendedModelMap;
                import org.slf4j.LoggerFactory;
                import test.statusfixture.services.DashboardService;
                import test.statusfixture.controllers.DashboardController;
                import java.util.UUID;
                import java.nio.file.Files;
                import java.nio.file.Path;
                import static org.junit.jupiter.api.Assertions.*;

                @SpringBootTest(classes = StatusProbeApplication.class)
                class DashboardStatusIntegrationTest {
                  @Autowired DashboardService service;
                  @Autowired DashboardController controller;

                  @Test void separatesErrorsAndContinuesAfterPostgresRollbackAndTimeout() throws Exception {
                    Logger logger = (Logger) LoggerFactory.getLogger(DashboardService.class);
                    ListAppender<ILoggingEvent> appender = new ListAppender<>();
                    appender.start();
                    logger.addAppender(appender);
                    try {
                      ExtendedModelMap model = new ExtendedModelMap();
                      assertEquals("dashboard/index", controller.index(model));
                      var results = (java.util.Map<String, DashboardService.DashboardResult>)
                              model.getAttribute("dashboardResults");
                      assertNotNull(results);
                      assertEquals(DashboardService.DashboardStatus.SUCCESS, results.get("successBefore").status());
                      assertEquals(42, ((Number) results.get("successBefore").rows().getFirst().get("value")).intValue());
                      assertEquals(DashboardService.DashboardStatus.EMPTY, results.get("empty").status());
                      assertTrue(results.get("empty").rows().isEmpty());
                      assertEquals(DashboardService.DashboardStatus.ERROR, results.get("sqlError").status());
                      assertEquals(DashboardService.DashboardErrorCode.QUERY_FAILED, results.get("sqlError").errorCode());
                      assertEquals(DashboardService.DashboardStatus.SUCCESS, results.get("successAfterSqlError").status());
                      assertEquals(1, ((Number) results.get("successAfterSqlError").rows().getFirst().get("value")).intValue());
                      var timeout = results.get("timeout");
                      assertEquals(DashboardService.DashboardStatus.ERROR, timeout.status());
                      assertTrue(timeout.errorCode() == DashboardService.DashboardErrorCode.QUERY_TIMEOUT
                              || timeout.errorCode() == DashboardService.DashboardErrorCode.QUERY_INTERRUPTED);
                      assertDoesNotThrow(() -> UUID.fromString(timeout.correlationId()));
                      assertEquals(DashboardService.DashboardStatus.SUCCESS, results.get("successAfterTimeout").status());
                      assertEquals(42, ((Number) results.get("successAfterTimeout").rows().getFirst().get("value")).intValue());
                      assertEquals(DashboardService.DashboardStatus.SUCCESS, results.get("nullValue").status());
                      assertNull(results.get("nullValue").rows().getFirst().get("value"));
                      assertEquals(DashboardService.DashboardStatus.SUCCESS, results.get("zeroCount").status());
                      assertEquals(0L, ((Number) results.get("zeroCount").rows().getFirst().get("value")).longValue());

                      for (String id : java.util.List.of("sqlError", "timeout")) {
                        var result = results.get(id);
                        var event = appender.list.stream()
                            .filter(item -> item.getFormattedMessage().contains(result.correlationId()))
                            .findFirst().orElseThrow();
                        assertTrue(event.getFormattedMessage().contains(id));
                        assertEquals(result.correlationId(), event.getArgumentArray()[1]);
                        assertNotNull(event.getThrowableProxy());
                        if (id.equals("sqlError")) {
                          assertTrue(event.getThrowableProxy().getMessage().contains("nonexistent_285_column"));
                        }
                      }
                      String responseJson = new ObjectMapper().writeValueAsString(results);
                      for (String secret : java.util.List.of("nonexistent_285_column", "SELECT pg_sleep",
                              "PSQLException", "SQLException", "jdbc:postgresql", "postgres")) {
                        assertFalse(responseJson.contains(secret), "Technical details leaked: " + secret);
                      }
                      String outputPath = System.getProperty("dashboard.status.results");
                      assertNotNull(outputPath);
                      Files.writeString(Path.of(outputPath), responseJson);
                    } finally {
                      logger.detachAppender(appender);
                    }
                  }
                }
                """;
    }

    private static String javaStringLiteral(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }
}
