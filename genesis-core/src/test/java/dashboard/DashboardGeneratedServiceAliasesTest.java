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
import java.net.URI;
import java.net.URLClassLoader;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.UUID;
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
        List<Map<String, Object>> rows = (List<Map<String, Object>>) resultRows(serviceData.get("duplicateIds"));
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
        assertEquals("ERROR", resultStatus(duplicateResult));
        assertTrue(resultRows(duplicateResult).isEmpty(),
                "The first null-valued column must not hide a duplicate alias");

        Object wrongCountResult = executeQuery.invoke(service.instance(),
                "wrong-alias-count", query, List.of(), List.of(generated.serviceAliases().get(0)), null);
        assertEquals("ERROR", resultStatus(wrongCountResult));
        assertTrue(resultRows(wrongCountResult).isEmpty(),
                "A result column count mismatch must not produce a partial row");

        Class<?> loggerFactory = service.classLoader().loadClass("org.slf4j.LoggerFactory");
        assertTrue(loggerFactory.getField("errorCount").getInt(null) >= 2,
                "Generated service must log alias/data-shape errors");
    }

    @Test
    void generatedServiceSeparatesSuccessEmptyAndErrorsWithCorrelationIds() throws Exception {
        GeneratedDashboard generated = generateDashboard();
        GeneratedService service = compileAndInvokeService(generated.serviceSource());
        Class<?> fakeEntityManagerClass = service.classLoader().loadClass("fixture.FakeEntityManager");
        Object fakeEntityManager = service.entityManager();

        fakeEntityManagerClass.getMethod("setResult", Object[].class)
                .invoke(fakeEntityManager, (Object) new Object[]{42, 1});
        Object success = executeGeneratedQuery(service, generated.sql(), generated.serviceAliases());
        assertEquals("SUCCESS", resultStatus(success));
        assertEquals(List.of(generated.serviceAliases().get(0), generated.serviceAliases().get(1)),
                new ArrayList<>(((Map<?, ?>) resultRows(success).getFirst()).keySet()));
        assertNull(resultComponent(success, "errorCode"));
        assertNull(resultComponent(success, "correlationId"));

        fakeEntityManagerClass.getMethod("setEmpty").invoke(fakeEntityManager);
        Object empty = executeGeneratedQuery(service, generated.sql(), generated.serviceAliases());
        assertEquals("EMPTY", resultStatus(empty));
        assertTrue(resultRows(empty).isEmpty());
        assertNull(resultComponent(empty, "errorCode"));
        assertNull(resultComponent(empty, "correlationId"));
        assertEquals(0, loggerFactoryErrorCount(service),
                "A successful empty result must not produce an error log");

        fakeEntityManagerClass.getMethod("setFailure", RuntimeException.class)
                .invoke(fakeEntityManager, new RuntimeException("PRIVATE_SQL_MARKER nonexistent_column"));
        Object error = executeGeneratedQuery(service, generated.sql(), generated.serviceAliases());
        assertEquals("ERROR", resultStatus(error));
        assertTrue(resultRows(error).isEmpty());
        assertEquals("QUERY_FAILED", resultComponent(error, "errorCode").toString());
        String correlationId = resultComponent(error, "correlationId").toString();
        assertDoesNotThrow(() -> UUID.fromString(correlationId));
        Class<?> loggerFactory = service.classLoader().loadClass("org.slf4j.LoggerFactory");
        assertEquals(correlationId, loggerFactory.getField("lastCorrelationId").get(null));
        assertTrue(String.valueOf(loggerFactory.getField("lastThrowable").get(null))
                .contains("PRIVATE_SQL_MARKER"));

        Class<?> timeoutClass = service.classLoader().loadClass("jakarta.persistence.QueryTimeoutException");
        RuntimeException timeout = (RuntimeException) timeoutClass
                .getConstructor(String.class).newInstance("timeout marker");
        fakeEntityManagerClass.getMethod("setFailure", RuntimeException.class).invoke(fakeEntityManager, timeout);
        Object timeoutResult = executeGeneratedQuery(service, generated.sql(), generated.serviceAliases());
        assertEquals("QUERY_TIMEOUT", resultComponent(timeoutResult, "errorCode").toString());
        assertDoesNotThrow(() -> UUID.fromString(resultComponent(timeoutResult, "correlationId").toString()));

        fakeEntityManagerClass.getMethod("setFailure", RuntimeException.class)
                .invoke(fakeEntityManager, new RuntimeException("outer", timeout));
        Object wrappedTimeout = executeGeneratedQuery(service, generated.sql(), generated.serviceAliases());
        assertEquals("QUERY_TIMEOUT", resultComponent(wrappedTimeout, "errorCode").toString());

        fakeEntityManagerClass.getMethod("setFailure", RuntimeException.class)
                .invoke(fakeEntityManager,
                        new RuntimeException("outer", new java.sql.SQLException("cancelled", "57014")));
        Object interrupted = executeGeneratedQuery(service, generated.sql(), generated.serviceAliases());
        assertEquals("QUERY_INTERRUPTED", resultComponent(interrupted, "errorCode").toString());
    }

    private static int loggerFactoryErrorCount(GeneratedService service) throws Exception {
        return service.classLoader().loadClass("org.slf4j.LoggerFactory").getField("errorCount").getInt(null);
    }

    @Test
    void generatedDashboardChromiumDistinguishesSuccessEmptySqlErrorAndTimeout() throws Exception {
        GeneratedDashboard generated = generateDashboard();
        Map<?, ?> serviceData = invokeGeneratedService(generated.serviceSource(), generated.serviceAliases());
        Map<Object, Object> dashboardResults = new java.util.LinkedHashMap<>(serviceData);

        Class<?> serviceClass = compileAndInvokeService(generated.serviceSource()).serviceClass();
        Class<?> resultClass = serviceClass.getDeclaredClasses()[0];
        Object empty = resultClass.getMethod("success", List.class).invoke(null, List.of());
        Class<?> errorCodeClass = java.util.Arrays.stream(serviceClass.getDeclaredClasses())
                .filter(Class::isEnum)
                .filter(type -> type.getSimpleName().equals("DashboardErrorCode"))
                .findFirst()
                .orElseThrow();
        var errorFactory = resultClass.getMethod("error", errorCodeClass, String.class);
        Object queryError = errorFactory.invoke(null,
                Enum.valueOf((Class) errorCodeClass, "QUERY_FAILED"), "28500000-0000-4000-8000-000000000001");
        Object timeout = errorFactory.invoke(null,
                Enum.valueOf((Class) errorCodeClass, "QUERY_TIMEOUT"), "28500000-0000-4000-8000-000000000002");
        dashboardResults.put("simpleColumn", empty);
        dashboardResults.put("repeatedIds", queryError);
        dashboardResults.put("kpi", timeout);
        dashboardResults.put("scatter", "invalid JSON payload");
        dashboardResults.put("map", Map.of("status", "SUCCESS"));

        Path renderedHtml = generateRenderedDashboardView(generated, dashboardResults);
        String rawHtml = Files.readString(renderedHtml);
        for (String secret : List.of("PRIVATE_SQL_MARKER", "nonexistent_285_column", "SELECT pg_sleep",
                "PSQLException", "SQLException", "jdbc:postgresql", "postgres")) {
            assertFalse(rawHtml.contains(secret), "Technical details leaked in raw generated HTML: " + secret);
        }
        Map<String, Object> dom = runInHeadlessChrome(renderedHtml);

        assertEquals("SUCCESS", dom.get("duplicateIdsStatus"));
        assertEquals("42", ((List<?>) dom.get("cells")).get(0));
        assertEquals("1", ((List<?>) dom.get("cells")).get(1));
        assertEquals("EMPTY", dom.get("simpleColumnStatus"));
        assertEquals(Boolean.TRUE, dom.get("simpleColumnEmptyVisible"));
        assertEquals("Aucune donnée disponible", dom.get("simpleColumnEmptyText"));
        assertEquals("ERROR", dom.get("repeatedIdsStatus"));
        assertEquals(Boolean.TRUE, dom.get("repeatedIdsErrorVisible"));
        assertEquals("Impossible de charger les données.", dom.get("repeatedIdsErrorText"));
        assertEquals("28500000-0000-4000-8000-000000000001", dom.get("repeatedIdsCorrelation"));
        assertEquals("ERROR", dom.get("kpiStatus"));
        assertEquals(Boolean.TRUE, dom.get("kpiErrorVisible"));
        assertEquals("Le délai de chargement a été dépassé.", dom.get("kpiTimeoutText"));
        assertEquals("28500000-0000-4000-8000-000000000002", dom.get("kpiCorrelation"));
        assertEquals("SUCCESS", dom.get("barChartStatus"),
                "A later successful visualization must remain rendered after error states");
        assertNull(dom.get("scatterStatus"),
                "A non-object result must not claim a valid dashboard status");
        assertEquals(Boolean.TRUE, dom.get("scatterErrorVisible"));
        assertEquals("SUCCESS", dom.get("mapStatus"),
                "The malformed response retains the backend status value");
        assertEquals(Boolean.TRUE, dom.get("mapErrorVisible"));
    }

    private static Object executeGeneratedQuery(GeneratedService service, String query, List<String> aliases)
            throws Exception {
        var method = service.serviceClass().getDeclaredMethod(
                "executeQuery", String.class, String.class, List.class, List.class, Integer.class);
        method.setAccessible(true);
        return method.invoke(service.instance(), "status-test", query, List.of(), aliases, null);
    }

    private static String resultStatus(Object result) throws ReflectiveOperationException {
        return resultComponent(result, "status").toString();
    }

    private static Object resultComponent(Object result, String method) throws ReflectiveOperationException {
        return result.getClass().getMethod(method).invoke(result);
    }

    private static List<?> resultRows(Object result) throws ReflectiveOperationException {
        return (List<?>) resultComponent(result, "rows");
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
        frameworkOptions.put("pageScripts", """
                <script src="https://cdn.jsdelivr.net/npm/chart.js@4.4.7/dist/chart.umd.min.js"></script>
                <script src="https://cdn.jsdelivr.net/npm/chartjs-plugin-datalabels@2.2.0/dist/chartjs-plugin-datalabels.min.js"></script>
                <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
                <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
                <script th:src="@{/js/dashboard.js}"></script>
                """);
        ViewsGenerator viewsGenerator = new ViewsGenerator(new GenesisTemplateEngine());
        viewsGenerator.generateMainLayout(
                framework, frameworkOptions, language, viewsTemplate,
                new TableMetadata[]{table}, temporaryDirectory.toString(), generated.projectName(), "test");
        viewsGenerator.generateDashboardView(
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
        Path chartJs = temporaryDirectory.resolve("aliases-chart.umd.min.js");
        Path dataLabels = temporaryDirectory.resolve("aliases-datalabels.min.js");
        downloadPinnedLibrary("https://cdn.jsdelivr.net/npm/chart.js@4.4.7/dist/chart.umd.min.js", chartJs);
        downloadPinnedLibrary("https://cdn.jsdelivr.net/npm/chartjs-plugin-datalabels@2.2.0/dist/chartjs-plugin-datalabels.min.js", dataLabels);
        String chartLibraries = "<script>" + Files.readString(chartJs) + "</script>\n"
                + "<script>" + Files.readString(dataLabels) + "\nChart.register(ChartDataLabels);</script>\n";
        String chartAndMapStubs = chartLibraries + """
                <script>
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
        if (html.contains(dashboardScript)) {
            html = html.replace(dashboardScript, chartAndMapStubs + inlineScript);
        } else if (html.contains("</body>")) {
            html = html.replace("</body>", chartAndMapStubs + inlineScript + "</body>");
        } else {
            html = html + chartAndMapStubs + inlineScript;
        }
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
                        const barCanvas = chart.querySelector("canvas");
                        const scatterCanvas = scatter.querySelector("canvas");
                        if (window.Chart && typeof Chart.getChart === "function") {
                            const barInstance = Chart.getChart(barCanvas);
                            if (barInstance) {
                                barCanvas.dataset.chartType = barInstance.config.type;
                                barCanvas.dataset.chartValues = JSON.stringify(barInstance.data.datasets[0].data);
                            }
                            const scatterInstance = Chart.getChart(scatterCanvas);
                            if (scatterInstance) {
                                scatterCanvas.dataset.chartValues = JSON.stringify(scatterInstance.data.datasets[0].data);
                            }
                        }
                        const state = id => widget(id).dataset.dashboardStatus;
                        const visible = (id, selector) => !widget(id).querySelector(selector).hidden;
                        const text = (id, selector) => widget(id).querySelector(selector).textContent.trim();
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
                            mapMarkers: map.querySelector(".dashboard-map-container").dataset.markerCount,
                            duplicateIdsStatus: state("duplicateIds"),
                            simpleColumnStatus: state("simpleColumn"),
                            simpleColumnEmptyVisible: visible("simpleColumn", "[data-dashboard-empty]"),
                            simpleColumnEmptyText: text("simpleColumn", "[data-dashboard-empty]"),
                            repeatedIdsStatus: state("repeatedIds"),
                            repeatedIdsErrorVisible: visible("repeatedIds", "[data-dashboard-error]"),
                            repeatedIdsErrorText: text("repeatedIds", "[data-dashboard-error-message]"),
                            repeatedIdsCorrelation: text("repeatedIds", "[data-dashboard-correlation-id]"),
                            kpiStatus: state("kpi"),
                            kpiErrorVisible: visible("kpi", "[data-dashboard-error]"),
                            kpiTimeoutText: text("kpi", "[data-dashboard-timeout-message]"),
                            kpiCorrelation: text("kpi", "[data-dashboard-correlation-id]"),
                            barChartStatus: state("barChart"),
                            scatterStatus: state("scatter"),
                            scatterErrorVisible: visible("scatter", "[data-dashboard-error]"),
                            mapStatus: state("map"),
                            mapErrorVisible: visible("map", "[data-dashboard-error]")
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

    private void downloadPinnedLibrary(String address, Path target) throws Exception {
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
        HttpRequest request = HttpRequest.newBuilder(URI.create(address)).timeout(Duration.ofSeconds(30)).GET().build();
        HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(200, response.statusCode(), "Unable to download pinned chart library: " + address);
        assertTrue(response.body().length > 1000, "Pinned chart library is unexpectedly small: " + address);
        Files.write(target, response.body());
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
                    Query setHint(String name, Object value);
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
                    public static String lastCorrelationId;
                    public static Throwable lastThrowable;
                    public static Logger getLogger(Class<?> type) {
                        return (message, values) -> {
                            errorCount++;
                            if (values.length > 3 && values[3] instanceof Throwable throwable) {
                                lastThrowable = throwable;
                            }
                            if (values.length > 1) lastCorrelationId = String.valueOf(values[1]);
                        };
                    }
                }
                """));
        sources.add(writeSource(stubs, "org/springframework/transaction/PlatformTransactionManager.java", """
                package org.springframework.transaction;
                public interface PlatformTransactionManager { }
                """));
        sources.add(writeSource(stubs, "org/springframework/transaction/TransactionDefinition.java", """
                package org.springframework.transaction;
                public interface TransactionDefinition {
                    int PROPAGATION_REQUIRES_NEW = 3;
                }
                """));
        sources.add(writeSource(stubs, "org/springframework/transaction/TransactionTimedOutException.java", """
                package org.springframework.transaction;
                public class TransactionTimedOutException extends RuntimeException {
                    public TransactionTimedOutException(String message) { super(message); }
                }
                """));
        sources.add(writeSource(stubs, "org/springframework/transaction/support/TransactionTemplate.java", """
                package org.springframework.transaction.support;
                public class TransactionTemplate {
                    public TransactionTemplate(org.springframework.transaction.PlatformTransactionManager manager) { }
                    public void setPropagationBehavior(int behavior) { }
                    public void setReadOnly(boolean readOnly) { }
                    public <T> T execute(java.util.function.Function<Object, T> action) {
                        return action.apply(null);
                    }
                }
                """));
        sources.add(writeSource(stubs, "jakarta/persistence/QueryTimeoutException.java", """
                package jakarta.persistence;
                public class QueryTimeoutException extends RuntimeException {
                    public QueryTimeoutException(String message) { super(message); }
                }
                """));
        sources.add(writeSource(stubs, "org/hibernate/QueryTimeoutException.java", """
                package org.hibernate;
                public class QueryTimeoutException extends RuntimeException {
                    public QueryTimeoutException(String message) { super(message); }
                }
                """));
        sources.add(writeSource(stubs, "org/springframework/dao/QueryTimeoutException.java", """
                package org.springframework.dao;
                public class QueryTimeoutException extends RuntimeException {
                    public QueryTimeoutException(String message) { super(message); }
                }
                """));
        sources.add(writeSource(stubs, "fixture/FakeEntityManager.java", """
                package fixture;
                public final class FakeEntityManager implements jakarta.persistence.EntityManager {
                    private Object[] override;
                    private RuntimeException failure;
                    private boolean empty;
                    public void setResult(Object[] result) { override = result; }
                    public void setFailure(RuntimeException failure) { this.failure = failure; }
                    public void setEmpty() { empty = true; }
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
                        return new FakeQuery(result, failure, empty);
                    }
                    private static final class FakeQuery implements jakarta.persistence.Query {
                        private final Object[] values;
                        private final RuntimeException failure;
                        private final boolean empty;
                        private FakeQuery(Object[] values, RuntimeException failure, boolean empty) {
                            this.values = values;
                            this.failure = failure;
                            this.empty = empty;
                        }
                        public jakarta.persistence.Query setHint(String name, Object value) { return this; }
                        public jakarta.persistence.Query setParameter(int position, Object value) { return this; }
                        public jakarta.persistence.Query setMaxResults(int maximum) { return this; }
                        public java.util.List<?> getResultList() {
                            if (failure != null) throw failure;
                            if (empty) return java.util.List.of();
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
        Object instance = serviceClass.getConstructor(
                classLoader.loadClass("org.springframework.transaction.PlatformTransactionManager"))
                .newInstance(new Object[]{null});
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
        Object queryResult = result.get("duplicateIds");
        assertEquals("SUCCESS", resultStatus(queryResult));
        assertEquals(aliases, new ArrayList<>(((Map<?, ?>) resultRows(queryResult).getFirst()).keySet()));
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
