package dashboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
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

import javax.tools.ToolProvider;
import java.lang.reflect.Field;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class DashboardGeneratedServiceAliasesTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void generatedServiceRetainsBothAliasValuesAndGeneratedJavascriptUsesThemInChrome() throws Exception {
        GeneratedDashboard generated = generateDashboard();
        Map<?, ?> serviceData = invokeGeneratedService(generated.serviceSource(), generated.serviceAliases());

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) serviceData.get("duplicateIds");
        assertEquals(1, rows.size());
        assertEquals(List.of(generated.serviceAliases().get(0), generated.serviceAliases().get(1)),
                new ArrayList<>(rows.getFirst().keySet()));
        assertEquals(42, rows.getFirst().get(generated.serviceAliases().get(0)));
        assertEquals(1, rows.getFirst().get(generated.serviceAliases().get(1)));

        Path renderedHtml = generateRenderedDashboardView(generated, serviceData);
        Map<String, Object> dom = runInHeadlessChrome(renderedHtml);

        assertEquals(List.of("vente.id", "client.id"), dom.get("headers"));
        assertEquals(generated.serviceAliases(), dom.get("keys"));
        assertEquals(List.of("42", "1"), dom.get("cells"));
        assertEquals("simpleId", dom.get("simpleKey"));
        assertEquals(List.of("42"), dom.get("simpleCells"));
        assertEquals(List.of("vente.id", "vente.id"), dom.get("repeatedHeaders"));
        assertEquals(List.of("sel_vente_id", "sel_vente_id_2"), dom.get("repeatedKeys"));
        assertEquals(List.of("42", "42"), dom.get("repeatedCells"));
        assertEquals("300", dom.get("kpi"));
        assertEquals("bar", dom.get("chartType"));
        assertEquals("[300]", dom.get("chartValues"));
        assertEquals("[{\"x\":4,\"y\":9,\"label\":\"Point A\"}]", dom.get("scatterValues"));
        assertEquals("1", dom.get("mapMarkers"));
        assertFalse(((List<?>) dom.get("headers")).stream().anyMatch(value -> value.toString().startsWith("sel_")));
    }

    @Test
    void generatedServiceRejectsNullThenDuplicateAliasAndAliasCountMismatch() throws Exception {
        GeneratedDashboard generated = generateDashboard();
        GeneratedService service = compileAndInvokeService(generated.serviceSource());
        Class<?> fakeEntityManagerClass = service.classLoader().loadClass("fixture.FakeEntityManager");
        Object fakeEntityManager = fakeEntityManagerClass.getConstructor().newInstance();
        service.inject(fakeEntityManager);
        fakeEntityManagerClass.getMethod("setResult", Object[].class)
                .invoke(fakeEntityManager, (Object) new Object[]{null, 1});

        var executeQuery = service.serviceClass().getDeclaredMethod(
                "executeQuery", String.class, String.class, List.class, List.class, Integer.class);
        executeQuery.setAccessible(true);
        String query = generated.sql();
        List<String> duplicateAliases = List.of(generated.serviceAliases().get(0), generated.serviceAliases().get(0));
        Object duplicateResult = executeQuery.invoke(service.instance(),
                "duplicate-alias", query, List.of(), duplicateAliases, null);
        assertTrue(((List<?>) duplicateResult).isEmpty(),
                "The first null-valued column must not hide a duplicate alias");

        Object wrongCountResult = executeQuery.invoke(service.instance(),
                "wrong-alias-count", query, List.of(), List.of(generated.serviceAliases().get(0)), null);
        assertTrue(((List<?>) wrongCountResult).isEmpty(),
                "A result column count mismatch must not produce a partial row");

        Class<?> loggerFactory = service.classLoader().loadClass("org.slf4j.LoggerFactory");
        assertTrue(loggerFactory.getField("errorCount").getInt(null) >= 2,
                "Generated service must log alias/data-shape errors");
    }

    private GeneratedDashboard generateDashboard() throws Exception {
        List<DashboardVisualizationGenerationModel> visualizations = List.of(
                visualization("duplicateIds", DashboardVisualizationType.TABLE, List.of(
                        field("id", "vente.id", DashboardFieldRole.COLUMN),
                        field("id", "client.id", DashboardFieldRole.COLUMN))),
                visualization("simpleColumn", DashboardVisualizationType.TABLE, List.of(
                        field("simpleId", "vente.id", DashboardFieldRole.COLUMN))),
                visualization("repeatedIds", DashboardVisualizationType.TABLE, List.of(
                        field("id", "vente.id", DashboardFieldRole.COLUMN),
                        field("id", "vente.id", DashboardFieldRole.COLUMN))),
                visualization("kpi", DashboardVisualizationType.KPI, List.of(
                        field("metric", "vente.montant", DashboardFieldRole.MEASURE))),
                visualization("barChart", DashboardVisualizationType.BAR_VERTICAL, List.of(
                        field("region", "vente.client_id", DashboardFieldRole.DIMENSION),
                        field("amount", "vente.montant", DashboardFieldRole.MEASURE))),
                visualization("scatter", DashboardVisualizationType.SCATTER, List.of(
                        field("xAxis", "vente.id", DashboardFieldRole.VALUE),
                        field("yAxis", "vente.montant", DashboardFieldRole.VALUE),
                        field("labelColumn", "vente.client_id", DashboardFieldRole.COLUMN))),
                visualization("map", DashboardVisualizationType.MAP, List.of(
                        field("latitude", "vente.id", DashboardFieldRole.LATITUDE),
                        field("longitude", "vente.client_id", DashboardFieldRole.LONGITUDE),
                        field("labelColumn", "vente.client_id", DashboardFieldRole.COLUMN),
                        field("mapValue", "vente.montant", DashboardFieldRole.MEASURE))));

        DashboardGenerationModel model = new DashboardGenerationModel();
        DashboardPageGenerationModel page = new DashboardPageGenerationModel();
        page.setId("main");
        page.setTitle("Dashboard");
        page.setVisualizations(new ArrayList<>(visualizations));
        model.setPages(new ArrayList<>(List.of(page)));

        Map<String, Object> metadata = SpringMvcDashboardMetadataProvider.getDashboardHashMap(model);
        HashMap<String, Object> renderData = new HashMap<>(metadata);
        String projectName = "AliasFixture";
        renderData.put("destinationFolder", temporaryDirectory.toString());
        renderData.put("projectName", projectName);
        renderData.put("groupLink", "test");
        renderData.put("groupLinkPath", "test");
        renderData.put("databaseType", "PostgreSQL");

        FrameworkMVC framework = loadSpringMvcFramework();
        FilesEdit serviceEdit = findDashboardFile(framework, "DashboardService");
        FilesEdit javascriptEdit = findDashboardFile(framework, "DashboardJavascript");
        ProjectGenerator.renderFilesEdits(List.of(serviceEdit, javascriptEdit), renderData);

        Path serviceSource = findGeneratedFile("DashboardService.java");
        Path javascriptSource = findGeneratedFile("dashboard.js");
        assertTrue(Files.readString(javascriptSource).contains("function renderTable"),
                "The generated JavaScript must be taken from frameworks-mvc.yaml");
        assertTrue(Files.readString(javascriptSource).contains("function renderScatter"));
        assertTrue(Files.readString(javascriptSource).contains("function renderMap"));

        DashboardQueryPlan firstPlan = visualizations.getFirst().getQueryPlan();
        List<String> serviceAliases = firstPlan.getSelections().stream()
                .map(DashboardQuerySelection::getAlias)
                .toList();
        String sql = String.valueOf(((List<Map<String, Object>>) metadata.get("dashboardQueries"))
                .getFirst().get("sql"));
        return new GeneratedDashboard(framework, metadata, serviceSource, javascriptSource,
                serviceAliases, sql, projectName);
    }

    private Path generateRenderedDashboardView(GeneratedDashboard generated, Map<?, ?> serviceData) throws Exception {
        FrameworkMVC framework = generated.framework();
        framework.setFrameworkSecurities();
        framework.setFrameworkCaching();
        framework.setViewsTemplate();
        framework.setFrontendLayout(new FrontendLayout());
        framework.setProjectBranding(new ProjectBranding());
        ViewsTemplate viewsTemplate = framework.getViewsTemplate().stream()
                .filter(template -> "DashboardViewTemplate".equals(template.getDashboardTemplate()))
                .findFirst()
                .orElseThrow();
        Language language = Stream.of(FileUtils.fromJson(Language[].class, Constantes.LANGUAGE_JSON))
                .flatMap(Stream::of)
                .filter(item -> item.getId() == Constantes.Java_ID)
                .findFirst()
                .orElseThrow();

        TableMetadata table = new TableMetadata();
        table.setTableName("vente");
        table.setClassName("Vente");
        table.setColumns(new ColumnMetadata[0]);
        table.setIsView(false);
        Map<String, Object> frameworkOptions = new HashMap<>();
        frameworkOptions.put("dashboardEnabled", true);
        frameworkOptions.put("enableAuth", false);
        frameworkOptions.put("cacheProvider", "");
        frameworkOptions.put("pageScripts", "");
        new ViewsGenerator(new GenesisTemplateEngine()).generateDashboardView(
                framework, frameworkOptions, language, viewsTemplate, generated.metadata(),
                new TableMetadata[]{table}, temporaryDirectory.toString(), generated.projectName(), "test");

        Path htmlPath = findGeneratedFile("index.html");
        String html = Files.readString(htmlPath);
        ObjectMapper mapper = new ObjectMapper();
        Pattern dataScript = Pattern.compile(
                "(?s)(<script type=\"application/json\"\\s+id=\"dashboard-data-([^\"]+)\"[^>]*>).*?(</script>)");
        Matcher matcher = dataScript.matcher(html);
        StringBuffer populatedHtml = new StringBuffer();
        while (matcher.find()) {
            Object rows = serviceData.get(matcher.group(2));
            assertNotNull(rows, "Generated service has no data for " + matcher.group(2));
            String replacement = matcher.group(1) + mapper.writeValueAsString(rows) + matcher.group(3);
            matcher.appendReplacement(populatedHtml, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(populatedHtml);
        html = populatedHtml.toString();

        String javascript = Files.readString(generated.javascriptSource());
        String chartAndMapStubs = """
                <script>
                window.ChartDataLabels = {};
                window.Chart = class {
                    static register() {}
                    static getChart() { return null; }
                    constructor(canvas, config) {
                        canvas.dataset.chartType = config.type;
                        canvas.dataset.chartValues = JSON.stringify(config.data.datasets[0].data);
                    }
                };
                const marker = {
                    addTo(map) {
                        if (map.container) {
                            map.container.dataset.markerCount = String(
                                Number(map.container.dataset.markerCount || 0) + 1
                            );
                        }
                        return this;
                    },
                    bindTooltip() { return this; },
                    bindPopup() { return this; }
                };
                window.L = {
                    map(container) {
                        return {
                            container,
                            setView() {},
                            fitBounds() {},
                            invalidateSize() {},
                            remove() {}
                        };
                    },
                    tileLayer() { return { addTo() { return this; } }; },
                    marker() { return marker; },
                    circleMarker() { return marker; }
                };
                </script>
                """;
        html = html.replaceAll("(?is)<script\\s+src=\"https://[^\"]+\"\\s*></script>", "");
        String inlineScript = "<script>" + javascript + "</script>";
        String dashboardScript = "<script th:src=\"@{/js/dashboard.js}\"></script>";
        assertTrue(html.contains(dashboardScript), "Generated dashboard view must reference dashboard.js");
        html = html.replace(dashboardScript, chartAndMapStubs + inlineScript);
        Path browserHtml = temporaryDirectory.resolve("dashboard-browser.html");
        Files.writeString(browserHtml, html);
        return browserHtml;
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
                    await page.waitForTimeout(100);
                    const dom = await page.evaluate(() => {
                        const widget = id => document.querySelector(
                            '[data-dashboard-id="' + id + '"]'
                        );
                        const table = widget("duplicateIds");
                        const simple = widget("simpleColumn");
                        const repeated = widget("repeatedIds");
                        const kpi = widget("kpi");
                        const chart = widget("barChart");
                        const scatter = widget("scatter");
                        const map = widget("map");
                        return {
                            headers: Array.from(table.querySelectorAll("thead th")).map(node => node.textContent),
                            keys: Array.from(table.querySelectorAll(".dashboard-field")).map(node => node.dataset.key),
                            cells: Array.from(table.querySelectorAll("tbody td")).map(node => node.textContent),
                            simpleKey: simple.querySelector(".dashboard-field").dataset.key,
                            simpleCells: Array.from(simple.querySelectorAll("tbody td")).map(node => node.textContent),
                            repeatedHeaders: Array.from(repeated.querySelectorAll("thead th")).map(node => node.textContent),
                            repeatedKeys: Array.from(repeated.querySelectorAll(".dashboard-field")).map(node => node.dataset.key),
                            repeatedCells: Array.from(repeated.querySelectorAll("tbody td")).map(node => node.textContent),
                            kpi: kpi.querySelector(".dashboard-kpi-value").textContent,
                            chartType: chart.querySelector("canvas").dataset.chartType,
                            chartValues: chart.querySelector("canvas").dataset.chartValues,
                            scatterValues: scatter.querySelector("canvas").dataset.chartValues,
                            mapMarkers: map.querySelector(".dashboard-map-container").dataset.markerCount
                        };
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
        boolean finished = process.waitFor(45, java.util.concurrent.TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            fail("Headless Chrome/Playwright DOM validation timed out");
        }
        String output = new String(process.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        assertEquals(0, process.exitValue(), output);
        String json = output.lines().filter(line -> line.startsWith("{")).reduce((first, second) -> second)
                .orElseThrow(() -> new AssertionError("Browser did not return DOM evidence: " + output));
        Map<?, ?> result = new ObjectMapper().readValue(json, Map.class);
        assertTrue(((List<?>) result.get("errors")).isEmpty(), output);
        @SuppressWarnings("unchecked")
        Map<String, Object> dom = (Map<String, Object>) result.get("dom");
        return dom;
    }

    private Path findPlaywrightModule() throws IOException {
        Path npmCache = Path.of(System.getProperty("user.home"), ".npm", "_npx");
        assertTrue(Files.isDirectory(npmCache), "Playwright npm cache is unavailable");
        try (Stream<Path> paths = Files.walk(npmCache, 6)) {
            return paths.filter(path -> path.getFileName().toString().equals("package.json"))
                    .filter(path -> path.getParent().getFileName().toString().equals("playwright"))
                    .findFirst()
                    .map(Path::getParent)
                    .orElseThrow(() -> new AssertionError("Playwright package is unavailable in the npm cache"));
        }
    }

    private FrameworkMVC loadSpringMvcFramework() throws IOException {
        FrameworkMVC framework = Stream.of(FileUtils.fromYaml(FrameworkMVC[].class, Constantes.FRAMEWORK_MVC_YAML))
                .flatMap(Stream::of)
                .filter(item -> item.getId() == Constantes.Spring_MVC_ID)
                .findFirst()
                .orElseThrow();
        framework.setFrameworkSecurities();
        framework.setFrameworkCaching();
        framework.setViewsTemplate();
        return framework;
    }

    private static FilesEdit findDashboardFile(FrameworkMVC framework, String fileType) {
        return framework.getDashboardFiles().stream()
                .filter(file -> fileType.equals(file.getFileType()))
                .findFirst()
                .orElseThrow();
    }

    private Path findGeneratedFile(String fileName) throws IOException {
        try (Stream<Path> paths = Files.walk(temporaryDirectory)) {
            return paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().equals(fileName))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("Generated file was not created: " + fileName));
        }
    }

    private static DashboardVisualizationGenerationModel visualization(
            String id, DashboardVisualizationType type, List<FieldDefinition> definitions) {
        DashboardVisualizationGenerationModel visualization = new DashboardVisualizationGenerationModel();
        visualization.setId(id);
        visualization.setTitle(id);
        visualization.setType(type);
        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.setSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        for (FieldDefinition definition : definitions) {
            DashboardQuerySelection selection = new DashboardQuerySelection();
            selection.setKey(definition.key());
            selection.setColumnName(definition.column());
            selection.setRole(definition.role());
            plan.getSelections().add(selection);
        }
        DashboardSelectionAliases.assign(plan);
        visualization.setQueryPlan(plan);
        return visualization;
    }

    private static FieldDefinition field(String key, String column, DashboardFieldRole role) {
        return new FieldDefinition(key, column, role);
    }

    private static GeneratedService compileAndInvokeService(Path serviceSource) throws Exception {
        Path sourceRoot = serviceSource.getParent().getParent().getParent().getParent().getParent().getParent();
        Path stubs = sourceRoot.resolve("test-stubs");
        Path classes = sourceRoot.resolve("compiled-service");
        Files.createDirectories(classes);
        List<Path> sources = new ArrayList<>();
        sources.add(writeSource(stubs, "org/springframework/stereotype/Service.java", """
                package org.springframework.stereotype;
                @java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.RUNTIME)
                @java.lang.annotation.Target(java.lang.annotation.ElementType.TYPE)
                public @interface Service { }
                """));
        sources.add(writeSource(stubs, "jakarta/persistence/PersistenceContext.java", """
                package jakarta.persistence;
                @java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.RUNTIME)
                @java.lang.annotation.Target(java.lang.annotation.ElementType.FIELD)
                public @interface PersistenceContext { }
                """));
        sources.add(writeSource(stubs, "jakarta/persistence/EntityManager.java", """
                package jakarta.persistence;
                public interface EntityManager {
                    Query createNativeQuery(String sql);
                }
                """));
        sources.add(writeSource(stubs, "jakarta/persistence/Query.java", """
                package jakarta.persistence;
                public interface Query {
                    Query setParameter(int position, Object value);
                    Query setMaxResults(int maximum);
                    java.util.List<?> getResultList();
                }
                """));
        sources.add(writeSource(stubs, "org/slf4j/Logger.java", """
                package org.slf4j;
                public interface Logger {
                    void error(String message, Object... values);
                }
                """));
        sources.add(writeSource(stubs, "org/slf4j/LoggerFactory.java", """
                package org.slf4j;
                public final class LoggerFactory {
                    public static int errorCount;
                    public static Logger getLogger(Class<?> type) {
                        return (message, values) -> errorCount++;
                    }
                }
                """));
        sources.add(writeSource(stubs, "fixture/FakeEntityManager.java", """
                package fixture;
                public final class FakeEntityManager implements jakarta.persistence.EntityManager {
                    private Object[] override;
                    public void setResult(Object[] result) { override = result; }
                    public jakarta.persistence.Query createNativeQuery(String sql) {
                        java.util.List<String> aliases = new java.util.ArrayList<>();
                        java.util.regex.Matcher matcher = java.util.regex.Pattern
                            .compile("\\\\s+AS\\\\s+\\\"([^\\\"]+)\\\"", java.util.regex.Pattern.CASE_INSENSITIVE)
                            .matcher(sql);
                        java.util.Map<String, Object> values = java.util.Map.ofEntries(
                            java.util.Map.entry("sel_vente_id", 42),
                            java.util.Map.entry("sel_vente_id_2", 42),
                            java.util.Map.entry("sel_client_id", 1),
                            java.util.Map.entry("simpleId", 42),
                            java.util.Map.entry("metric", 300),
                            java.util.Map.entry("region", "Nord"),
                            java.util.Map.entry("amount", 300),
                            java.util.Map.entry("xAxis", 4),
                            java.util.Map.entry("yAxis", 9),
                            java.util.Map.entry("labelColumn", "Point A"),
                            java.util.Map.entry("latitude", 42),
                            java.util.Map.entry("longitude", 1),
                            java.util.Map.entry("mapValue", 300));
                        while (matcher.find()) aliases.add(matcher.group(1));
                        Object[] result = override;
                        if (result == null) {
                            result = aliases.stream().map(values::get).toArray();
                        }
                        return new FakeQuery(result);
                    }
                    private static final class FakeQuery implements jakarta.persistence.Query {
                        private final Object[] values;
                        private FakeQuery(Object[] values) { this.values = values; }
                        public jakarta.persistence.Query setParameter(int position, Object value) { return this; }
                        public jakarta.persistence.Query setMaxResults(int maximum) { return this; }
                        public java.util.List<?> getResultList() {
                            return java.util.Collections.singletonList(values);
                        }
                    }
                }
                """));
        sources.add(serviceSource);

        var compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler, "A JDK compiler is required for generated service validation");
        List<String> arguments = new ArrayList<>(List.of("-proc:none", "-d", classes.toString()));
        sources.stream().map(Path::toString).forEach(arguments::add);
        assertEquals(0, compiler.run(null, null, null, arguments.toArray(String[]::new)),
                "Generated DashboardService did not compile");
        URLClassLoader classLoader = new URLClassLoader(new URL[]{classes.toUri().toURL()},
                ClassLoader.getPlatformClassLoader());
        String serviceClassName = "test.aliasfixture.services.DashboardService";
        Class<?> serviceClass = classLoader.loadClass(serviceClassName);
        Object instance = serviceClass.getConstructor().newInstance();
        Object fakeEntityManager = classLoader.loadClass("fixture.FakeEntityManager").getConstructor().newInstance();
        Field entityManager = serviceClass.getDeclaredField("entityManager");
        entityManager.setAccessible(true);
        entityManager.set(instance, fakeEntityManager);
        return new GeneratedService(classLoader, serviceClass, instance, fakeEntityManager);
    }

    private static Path writeSource(Path root, String relativePath, String content) throws IOException {
        Path source = root.resolve(relativePath);
        Files.createDirectories(source.getParent());
        Files.writeString(source, content);
        return source;
    }

    private Map<?, ?> invokeGeneratedService(Path serviceSource, List<String> aliases) throws Exception {
        GeneratedService service = compileAndInvokeService(serviceSource);
        @SuppressWarnings("unchecked")
        Map<?, ?> result = (Map<?, ?>) service.serviceClass().getMethod("loadDashboard").invoke(service.instance());
        assertEquals(aliases, new ArrayList<>(((Map<?, ?>) ((List<?>) result.get("duplicateIds")).getFirst()).keySet()));
        return result;
    }

    private record FieldDefinition(String key, String column, DashboardFieldRole role) { }

    private record GeneratedDashboard(
            FrameworkMVC framework,
            Map<String, Object> metadata,
            Path serviceSource,
            Path javascriptSource,
            List<String> serviceAliases,
            String sql,
            String projectName) { }

    private record GeneratedService(
            URLClassLoader classLoader,
            Class<?> serviceClass,
            Object instance,
            Object entityManager) {
        private void inject(Object fakeEntityManager) throws ReflectiveOperationException {
            var field = serviceClass.getDeclaredField("entityManager");
            field.setAccessible(true);
            field.set(instance, fakeEntityManager);
        }
    }
}
