package dashboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.labs.genesis.config.Constantes;
import org.labs.genesis.config.langage.FrameworkMVC;
import org.labs.genesis.config.langage.Language;
import org.labs.genesis.config.langage.ViewsTemplate;
import org.labs.genesis.config.langage.FilesEdit;
import org.labs.genesis.config.langage.generator.project.ProjectGenerator;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.dashboard.generation.model.DashboardGenerationModel;
import org.labs.genesis.dashboard.generation.model.DashboardPageGenerationModel;
import org.labs.genesis.dashboard.generation.model.DashboardVisualizationGenerationModel;
import org.labs.genesis.dashboard.model.DashboardDataSource;
import org.labs.genesis.dashboard.model.DashboardField;
import org.labs.genesis.dashboard.model.DashboardLayout;
import org.labs.genesis.dashboard.model.DashboardQueryOptions;
import org.labs.genesis.dashboard.model.DashboardFilter;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardFieldRole;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardLogicalOperator;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardSourceType;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardVisualizationType;
import org.labs.genesis.dashboard.query.DashboardQueryPlan;
import org.labs.genesis.dashboard.query.DashboardQuerySelection;
import org.labs.genesis.dashboard.technology.springmvc.metadata.SpringMvcDashboardMetadataProvider;
import org.labs.genesis.engine.GenesisTemplateEngine;
import org.labs.genesis.frontend.generator.ViewsGenerator;
import org.labs.genesis.frontend.generator.model.FrontendLayout;
import org.labs.genesis.frontend.generator.model.ProjectBranding;
import org.labs.utils.FileUtils;

import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import java.lang.reflect.Method;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.net.URL;
import java.net.URI;
import java.net.URLClassLoader;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class DashboardHtmlEscapingIntegrationTest {

    private static final String PROJECT_NAME = "EscapingFixture";
    private static final String GROUP_LINK = "test";
    private static final String RAW_VALUE = "Crème d'été & <em>client</em> \"2026\"";
    private static final String DIRECTIVE_TITLE =
            "${projectName} {{newline}} {{removeLine}} {{#if true}} $[thymeleafDollar] [[${projectName}]]";

    @TempDir
    Path temporaryDirectory;

    @Test
    void compilesGeneratedSourcesAndPreservesRuntimeJavaLiterals() throws Exception {
        FrameworkMVC framework = loadSpringMvcFramework();
        DashboardGenerationModel dashboard = dashboardWithSpecialValues();
        HashMap<String, Object> metadata = SpringMvcDashboardMetadataProvider.getDashboardHashMap(dashboard);
        renderDashboardSources(framework, metadata);
        compileGeneratedServiceAndController(dashboard);
    }

    @Test
    void rendersEscapedJsonBlocksThroughThymeleaf() throws Exception {
        GeneratedView generated = generatedView();
        renderDashboardSources(generated.framework(), generated.metadata());
        Map<String, Object> controllerModel = compileGeneratedServiceAndController(generated.dashboard());
        List<String> visualizationIds = generated.dashboard().getPages().stream()
                .flatMap(page -> page.getVisualizations().stream())
                .map(DashboardVisualizationGenerationModel::getId)
                .toList();
        Map<?, ?> controllerResults = (Map<?, ?>) controllerModel.get("dashboardResults");
        List<?> controllerResultsByIndex = (List<?>) controllerModel.get("dashboardResultsByIndex");
        Map<String, Object> renderedControllerModel = new HashMap<>(controllerModel);
        renderedControllerModel.put("dashboardVisualizationIds", visualizationIds);
        assertEquals(visualizationIds.size(), controllerResultsByIndex.size());
        for (int index = 0; index < visualizationIds.size(); index++) {
            String id = visualizationIds.get(index);
            assertTrue(controllerResults.containsKey(id), "Controller results are missing visualization " + id);
            assertNotNull(controllerResults.get(id), "Controller returned a null result for " + id);
            assertSame(controllerResults.get(id), controllerResultsByIndex.get(index),
                    "Controller result index does not match visualization " + id);
        }

        String template = Files.readString(generated.page());
        String controllerHtml = renderThymeleaf(template, generated.dashboard(), renderedControllerModel);
        assertControllerEmptyJsonBlocks(controllerHtml);

        Map<String, Object> successfulResults = new HashMap<>(browserResults());
        successfulResults.put("kpi", Map.of("status", "EMPTY", "rows", List.of()));
        successfulResults.put("chart", Map.of(
                "status", "ERROR", "rows", List.of(), "errorCode", "QUERY_FAILED",
                "correlationId", "test-correlation-id"));
        Map<String, Object> thymeleafModel = new HashMap<>(renderedControllerModel);
        thymeleafModel.put("dashboardResultsByIndex", resultsByIndex(visualizationIds, successfulResults));
        String html = renderThymeleaf(template, generated.dashboard(), thymeleafModel);
        assertDashboardJsonBlocks(html);
        assertTrue(html.contains("&lt;em&gt;test&lt;/em&gt;"));
        assertTrue(html.contains("&#36;&#123;projectName&#125;"));
        assertFalse(html.contains("${projectName}"));
        assertFalse(html.contains("{{newline}}"));
    }

    @Test
    void rendersLiteralValuesInChromiumUsingSimulatedServiceResults() throws Exception {
        GeneratedView generated = generatedView();
        String html = Files.readString(generated.page());
        assertTrue(html.contains("&lt;em&gt;test&lt;/em&gt;"));
        assertTrue(html.contains("&#36;&#123;projectName&#125;"));
        String browserHtml = prepareBrowserHtml(insertSimulatedResults(html));
        Path browserPage = temporaryDirectory.resolve("dashboard-browser.html");
        Files.writeString(browserPage, browserHtml, StandardCharsets.UTF_8);
        Map<?, ?> evidence = runChromiumAndReadEvidence(browserPage);

        assertEquals(2, ((List<?>) evidence.get("pageTitles")).size());
        assertEquals("Ventes <em>test</em>", ((List<?>) evidence.get("pageTitles")).get(0));
        assertEquals(DIRECTIVE_TITLE, ((List<?>) evidence.get("pageTitles")).get(1));
        assertEquals(0, ((Number) evidence.get("titleMarkupChildren")).intValue());
        assertEquals(RAW_VALUE, evidence.get("tableCell"));
        assertEquals(0, ((Number) evidence.get("tableCellMarkupChildren")).intValue());
        assertEquals("€<&150 & fin", evidence.get("kpiText"));
        assertEquals("Ventes \"mensuelles\"", evidence.get("barLegendX"));
        assertEquals("Titre \" onmouseover=\"window.__dashboardInjected=true",
                evidence.get("barLegendTitle"));
        assertEquals("€<&", evidence.get("barPrefix"));
        assertEquals(" & fin", evidence.get("barSuffix"));
        assertEquals("Clients & fournisseurs", evidence.get("chartLabel"));
        assertEquals(RAW_VALUE, evidence.get("mapTooltip"));
        assertEquals(true, evidence.get("mapPopupIsEscaped"));
        assertEquals("Ventes \"mensuelles\"", evidence.get("mapLegendTitle"));
        assertEquals(List.of(
                "Clients & fournisseurs",
                "Chiffre d'affaires \"2026\"",
                DIRECTIVE_TITLE,
                "Carte <em>clients</em>"),
                evidence.get("visualizationTitles"));
        assertEquals(false, evidence.get("barHasInjectedHandler"));
        assertAll(
                () -> assertEquals(false, evidence.get("fieldHasInjectedHandler")),
                () -> assertEquals(false, evidence.get("injectedCodeExecuted")));
    }

    private GeneratedView generatedView() throws Exception {
        FrameworkMVC framework = loadSpringMvcFramework();
        DashboardGenerationModel dashboard = dashboardWithSpecialValues();
        HashMap<String, Object> metadata = SpringMvcDashboardMetadataProvider.getDashboardHashMap(dashboard);
        Path page = renderDashboardPage(framework, metadata);
        return new GeneratedView(framework, dashboard, metadata, page);
    }

    private record GeneratedView(
            FrameworkMVC framework,
            DashboardGenerationModel dashboard,
            HashMap<String, Object> metadata,
            Path page) {
    }

    private DashboardGenerationModel dashboardWithSpecialValues() {
        DashboardGenerationModel dashboard = new DashboardGenerationModel();
        dashboard.setEnabled(true);

        DashboardPageGenerationModel firstPage = page("overview<&\"", "Ventes <em>test</em>");
        DashboardVisualizationGenerationModel table = visualization(
                "table<&\"id", "Clients & fournisseurs", DashboardVisualizationType.TABLE,
                List.of(field("clientAlias", "vente.client_id", DashboardFieldRole.COLUMN)));
        table.getQueryPlan().getSelections().getFirst()
                .setKey("logicalKey\" onmouseover=\"window.__dashboardInjected=true");
        table.getOptions().put("legendX", "Ventes \"mensuelles\"");
        table.getOptions().put("legendTitle", "Titre & <strong>littéral</strong>");
        firstPage.getVisualizations().add(table);

        DashboardVisualizationGenerationModel kpi = visualization(
                "kpi", "Chiffre d'affaires \"2026\"", DashboardVisualizationType.KPI,
                List.of(field("metricAlias", "vente.montant", DashboardFieldRole.MEASURE)));
        kpi.getOptions().put("valuePrefix", "€<&");
        kpi.getOptions().put("valueSuffix", " & fin");
        firstPage.getVisualizations().add(kpi);

        DashboardVisualizationGenerationModel chart = visualization(
                "chart", DIRECTIVE_TITLE, DashboardVisualizationType.BAR_VERTICAL,
                List.of(
                        field("xAxis", "vente.client_id", DashboardFieldRole.DIMENSION),
                        field("yAxis", "vente.montant", DashboardFieldRole.MEASURE)));
        chart.getOptions().put("legendX", "Ventes \"mensuelles\"");
        chart.getOptions().put("legendY", "Montant <brut>");
        chart.getOptions().put("legendTitle", "Titre \" onmouseover=\"window.__dashboardInjected=true");
        chart.getOptions().put("valuePrefix", "€<&");
        chart.getOptions().put("valueSuffix", " & fin");
        firstPage.getVisualizations().add(chart);
        dashboard.getPages().add(firstPage);

        DashboardPageGenerationModel secondPage = page("map-page", DIRECTIVE_TITLE);
        DashboardVisualizationGenerationModel map = visualization(
                "map", "Carte <em>clients</em>", DashboardVisualizationType.MAP,
                List.of(
                        field("latitude", "vente.latitude", DashboardFieldRole.LATITUDE),
                        field("longitude", "vente.longitude", DashboardFieldRole.LONGITUDE),
                        field("label", "vente.client_id", DashboardFieldRole.COLUMN),
                        field("amount", "vente.montant", DashboardFieldRole.MEASURE)));
        map.getOptions().put("legendTitle", "Ventes \"mensuelles\"");
        secondPage.getVisualizations().add(map);
        dashboard.getPages().add(secondPage);
        return dashboard;
    }

    private DashboardPageGenerationModel page(String id, String title) {
        DashboardPageGenerationModel page = new DashboardPageGenerationModel();
        page.setId(id);
        page.setTitle(title);
        return page;
    }

    private DashboardVisualizationGenerationModel visualization(
            String id, String title, DashboardVisualizationType type, List<DashboardField> fields) {
        DashboardVisualizationGenerationModel visualization = new DashboardVisualizationGenerationModel();
        visualization.setId(id);
        visualization.setTitle(title);
        visualization.setType(type);
        visualization.setLayout(new DashboardLayout(0, 0, 6, 4));
        visualization.setFields(new ArrayList<>(fields));
        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.setSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        for (DashboardField field : fields) {
            plan.getSelections().add(new DashboardQuerySelection(
                    field.getKey(), field.getColumnName(), field.getKey(), field.getRole(), null));
        }
        if (type == DashboardVisualizationType.BAR_VERTICAL) {
            plan.getGroupBy().add("vente.client_id");
        }
        if (type == DashboardVisualizationType.MAP) {
            plan.getGroupBy().clear();
        }
        if (id.equals("chart<&\"id")) {
            DashboardQueryOptions options = new DashboardQueryOptions();
            options.getFilters().add(new DashboardFilter(
                    "vente.client_id", "EQ",
                    "Ligne \"1\" \\\\ chemin\nCrème & ${projectName} {{newline}}",
                    DashboardLogicalOperator.AND));
            plan.setOptions(options);
        }
        visualization.setQueryPlan(plan);
        return visualization;
    }

    private DashboardField field(String key, String column, DashboardFieldRole role) {
        return new DashboardField(key, column, role);
    }

    private void renderDashboardSources(FrameworkMVC framework, HashMap<String, Object> dashboardMetadata)
            throws Exception {
        HashMap<String, Object> renderData = new HashMap<>(dashboardMetadata);
        renderData.put("destinationFolder", temporaryDirectory.toString());
        renderData.put("projectName", PROJECT_NAME);
        renderData.put("groupLink", GROUP_LINK);
        renderData.put("groupLinkPath", GROUP_LINK.replace('.', '/'));
        renderData.put("databaseType", "PostgreSQL");
        List<FilesEdit> dashboardFiles = framework.getDashboardFiles().stream()
                .filter(file -> List.of("DashboardService", "DashboardController")
                        .contains(file.getFileType()))
                .toList();
        assertEquals(2, dashboardFiles.size());
        ProjectGenerator.renderFilesEdits(dashboardFiles, renderData);
    }

    private Map<String, Object> compileGeneratedServiceAndController(DashboardGenerationModel dashboard)
            throws Exception {
        Path sourceRoot = temporaryDirectory.resolve(
                "EscapingFixture/src/main/java/test/escapingfixture");
        Path service = sourceRoot.resolve("services/DashboardService.java");
        Path controller = sourceRoot.resolve("controllers/DashboardController.java");
        assertTrue(Files.isRegularFile(service));
        assertTrue(Files.isRegularFile(controller));

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler, "A JDK compiler is required for generated-source validation");
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager fileManager =
                     compiler.getStandardFileManager(diagnostics, null, StandardCharsets.UTF_8)) {
            Iterable<? extends JavaFileObject> units =
                    fileManager.getJavaFileObjects(service.toFile(), controller.toFile());
            List<String> options = List.of(
                    "-proc:none",
                    "-classpath", generatedCompileClasspath(),
                    "-d", temporaryDirectory.resolve("generated-classes").toString());
            boolean compiled = compiler.getTask(null, fileManager, diagnostics, options, null, units).call();
            assertTrue(compiled, diagnostics.getDiagnostics().toString());
        }
        return assertGeneratedJavaLiteralsAtRuntime(dashboard);
    }

    private Map<String, Object> assertGeneratedJavaLiteralsAtRuntime(DashboardGenerationModel dashboard)
            throws Exception {
        String classpath = generatedCompileClasspath();
        URL[] locations = Arrays.stream(classpath.split(Pattern.quote(System.getProperty("path.separator"))))
                .filter(value -> !value.isBlank())
                .map(Path::of)
                .map(path -> {
                    try {
                        return path.toUri().toURL();
                    } catch (IOException exception) {
                        throw new IllegalStateException(exception);
                    }
                })
                .toArray(URL[]::new);
        Path classes = temporaryDirectory.resolve("generated-classes");
        URL[] urls = Arrays.copyOf(locations, locations.length + 1);
        urls[locations.length] = classes.toUri().toURL();
        try (URLClassLoader loader = new URLClassLoader(urls, Thread.currentThread().getContextClassLoader())) {
            Class<?> transactionManagerType = loader.loadClass(
                    "org.springframework.transaction.PlatformTransactionManager");
            Class<?> statusType = loader.loadClass(
                    "org.springframework.transaction.support.SimpleTransactionStatus");
            Object status = statusType.getConstructor().newInstance();
            Object transactionManager = Proxy.newProxyInstance(loader, new Class<?>[]{transactionManagerType},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "getTransaction" -> status;
                        case "commit", "rollback" -> null;
                        case "toString" -> "test transaction manager";
                        default -> defaultValue(method.getReturnType());
                    });

            Class<?> entityManagerType = loader.loadClass("jakarta.persistence.EntityManager");
            Class<?> queryType = loader.loadClass("jakarta.persistence.Query");
            Object[] queryReference = new Object[1];
            queryReference[0] = Proxy.newProxyInstance(loader, new Class<?>[]{queryType},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "getResultList" -> List.of();
                        case "setHint", "setParameter", "setMaxResults" -> proxy;
                        default -> defaultValue(method.getReturnType());
                    });
            Object entityManager = Proxy.newProxyInstance(loader, new Class<?>[]{entityManagerType},
                    (proxy, method, args) -> method.getName().equals("createNativeQuery")
                            ? queryReference[0] : defaultValue(method.getReturnType()));

            String packagePrefix = "test.escapingfixture.";
            Class<?> serviceType = loader.loadClass(packagePrefix + "services.DashboardService");
            Constructor<?> serviceConstructor = serviceType.getConstructor(transactionManagerType);
            Object service = serviceConstructor.newInstance(transactionManager);
            Field entityManagerField = serviceType.getDeclaredField("entityManager");
            entityManagerField.setAccessible(true);
            entityManagerField.set(service, entityManager);
            Class<?> controllerType = loader.loadClass(packagePrefix + "controllers.DashboardController");
            Object controller = controllerType.getConstructor(serviceType).newInstance(service);
            Class<?> modelType = loader.loadClass("org.springframework.ui.Model");
            Map<String, Object> modelValues = new HashMap<>();
            Object model = Proxy.newProxyInstance(loader, new Class<?>[]{modelType}, (proxy, method, args) -> {
                if (method.getName().equals("addAttribute") && args != null && args.length == 2) {
                    modelValues.put(String.valueOf(args[0]), args[1]);
                    return proxy;
                }
                return defaultValue(method.getReturnType());
            });
            controllerType.getMethod("index", modelType).invoke(controller, model);

            List<?> actualPages = (List<?>) modelValues.get("dashboardPages");
            List<?> expectedPages = dashboard.getPages().stream()
                    .map(page -> Map.of("id", page.getId(), "title", page.getTitle()))
                    .toList();
            assertEquals(expectedPages, actualPages);
            List<?> expectedIds = dashboard.getPages().stream()
                    .flatMap(page -> page.getVisualizations().stream())
                    .map(DashboardVisualizationGenerationModel::getId)
                    .toList();
            Map<?, ?> results = (Map<?, ?>) modelValues.get("dashboardResults");
            assertEquals(expectedIds.size(), results.size());
            List<?> resultsByIndex = (List<?>) modelValues.get("dashboardResultsByIndex");
            assertEquals(expectedIds.size(), resultsByIndex.size());
            for (int index = 0; index < expectedIds.size(); index++) {
                String id = (String) expectedIds.get(index);
                assertTrue(results.containsKey(id), "Generated result map is missing visualization " + id);
                assertNotNull(results.get(id), "Generated result map contains null for visualization " + id);
                assertSame(results.get(id), resultsByIndex.get(index));
            }
            assertTrue(results.values().stream().allMatch(result -> {
                try {
                    return "EMPTY".equals(String.valueOf(result.getClass().getMethod("status").invoke(result)));
                } catch (ReflectiveOperationException exception) {
                    throw new IllegalStateException(exception);
                }
            }));
            return modelValues;
        } catch (InvocationTargetException exception) {
            throw new AssertionError("Generated controller threw during literal round-trip", exception.getCause());
        }
    }

    private Object defaultValue(Class<?> returnType) {
        if (!returnType.isPrimitive() || returnType == void.class) {
            return null;
        }
        if (returnType == boolean.class) return false;
        if (returnType == char.class) return '\0';
        if (returnType == byte.class) return (byte) 0;
        if (returnType == short.class) return (short) 0;
        if (returnType == int.class) return 0;
        if (returnType == long.class) return 0L;
        if (returnType == float.class) return 0F;
        if (returnType == double.class) return 0D;
        return null;
    }

    private String generatedCompileClasspath() throws Exception {
        Set<String> entries = new LinkedHashSet<>();
        String systemClasspath = System.getProperty("java.class.path");
        if (systemClasspath != null && !systemClasspath.isBlank()) {
            entries.addAll(Arrays.asList(systemClasspath.split(Pattern.quote(System.getProperty("path.separator")))));
        }
        for (ClassLoader loader = Thread.currentThread().getContextClassLoader();
             loader != null;
             loader = loader.getParent()) {
            if (loader instanceof URLClassLoader urlClassLoader) {
                for (URL url : urlClassLoader.getURLs()) {
                    if ("file".equals(url.getProtocol())) {
                        entries.add(Path.of(url.toURI()).toString());
                    }
                }
            }
        }
        Path dependencyCache = Path.of(
                System.getProperty("user.home"), ".gradle", "caches", "modules-2", "files-2.1");
        if (Files.isDirectory(dependencyCache)) {
            for (String artifact : List.of(
                    "jakarta.persistence-api", "hibernate-core", "slf4j-api",
                    "spring-aop", "spring-beans", "spring-context", "spring-core",
                    "spring-expression", "spring-jcl", "spring-tx", "spring-web", "spring-webmvc",
                    "thymeleaf", "thymeleaf-spring6", "attoparser", "unbescape", "ognl", "javassist")) {
                try (Stream<Path> paths = Files.walk(dependencyCache)) {
                    paths.filter(Files::isRegularFile)
                            .filter(path -> path.getFileName().toString().startsWith(artifact + "-"))
                            .filter(path -> path.getFileName().toString().endsWith(".jar"))
                            .filter(path -> !path.getFileName().toString().contains("-sources"))
                            .filter(path -> !path.getFileName().toString().contains("-javadoc"))
                            .forEach(path -> entries.add(path.toString()));
                }
            }
        }
        Assumptions.assumeTrue(entries.stream().anyMatch(path -> path.contains("jakarta.persistence-api"))
                        && entries.stream().anyMatch(path -> path.contains("spring-tx"))
                        && entries.stream().anyMatch(path -> path.contains("spring-webmvc"))
                        && entries.stream().anyMatch(path -> path.contains("thymeleaf-spring6"))
                        && entries.stream().anyMatch(path -> path.contains("thymeleaf-")),
                "Spring/JPA/Thymeleaf application dependencies are not available for generated-source validation");
        return String.join(System.getProperty("path.separator"), entries);
    }

    private Path renderDashboardPage(FrameworkMVC framework, HashMap<String, Object> metadata) throws Exception {
        framework.setFrameworkSecurities();
        framework.setFrameworkCaching();
        framework.setViewsTemplate();
        framework.setFrontendLayout(new FrontendLayout());
        framework.setProjectBranding(new ProjectBranding());
        ViewsTemplate template = framework.getViewsTemplate().stream()
                .filter(candidate -> "DashboardViewTemplate".equals(candidate.getDashboardTemplate()))
                .findFirst().orElseThrow();
        Language language = Arrays.stream(FileUtils.fromJson(Language[].class, Constantes.LANGUAGE_JSON))
                .filter(candidate -> candidate.getId() == Constantes.Java_ID)
                .findFirst().orElseThrow();
        TableMetadata source = new TableMetadata();
        source.setTableName("vente");
        source.setClassName("Vente");
        source.setColumns(new org.labs.genesis.connexion.model.ColumnMetadata[0]);
        source.setIsView(false);
        Map<String, Object> frameworkOptions = Map.of(
                "dashboardEnabled", true,
                "enableAuth", false,
                "cacheProvider", "",
                "pageScripts", """
                        <script src="https://cdn.jsdelivr.net/npm/chart.js@4.4.7/dist/chart.umd.min.js"></script>
                        <script src="https://cdn.jsdelivr.net/npm/chartjs-plugin-datalabels@2.2.0/dist/chartjs-plugin-datalabels.min.js"></script>
                        <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
                        <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
                        <script th:src="@{/js/dashboard.js}"></script>
                        """);
        ViewsGenerator viewsGenerator = new ViewsGenerator(new GenesisTemplateEngine());
        viewsGenerator.generateMainLayout(
                framework, frameworkOptions, language, template,
                new TableMetadata[]{source}, temporaryDirectory.toString(), PROJECT_NAME, GROUP_LINK);
        viewsGenerator.generateDashboardView(
                framework, frameworkOptions, language, template, metadata,
                new TableMetadata[]{source}, temporaryDirectory.toString(), PROJECT_NAME, GROUP_LINK);
        try (Stream<Path> paths = Files.walk(temporaryDirectory)) {
            return paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().equals("index.html"))
                    .findFirst().orElseThrow();
        }
    }

    private String insertSimulatedResults(String html) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        Map<String, Object> results = browserResults();
        Pattern pattern = Pattern.compile(
                "(?s)(<script\\s+type=\"application/json\"\\s+id=\"dashboard-data-([^\"]+)\"[^>]*>).*?(</script>)");
        Matcher matcher = pattern.matcher(html);
        StringBuffer populated = new StringBuffer();
        int count = 0;
        while (matcher.find()) {
            String id = decodeHtmlAttribute(matcher.group(2));
            Object result = results.get(id);
            assertNotNull(result, "Missing simulated server result for " + id);
            matcher.appendReplacement(populated, Matcher.quoteReplacement(
                    matcher.group(1) + mapper.writeValueAsString(result) + matcher.group(3)));
            count++;
        }
        matcher.appendTail(populated);
        assertEquals(4, count, "Every visualization needs one mocked service result");
        return populated.toString();
    }

    private String prepareBrowserHtml(String html) throws Exception {
        String javascript = dashboardJavascript();
        Path chartJs = temporaryDirectory.resolve("escaping-chart.umd.min.js");
        Path dataLabels = temporaryDirectory.resolve("escaping-datalabels.min.js");
        downloadPinnedLibrary("https://cdn.jsdelivr.net/npm/chart.js@4.4.7/dist/chart.umd.min.js", chartJs);
        downloadPinnedLibrary("https://cdn.jsdelivr.net/npm/chartjs-plugin-datalabels@2.2.0/dist/chartjs-plugin-datalabels.min.js", dataLabels);
        String chartLibraries = "<script>" + Files.readString(chartJs) + "</script>\n"
                + "<script>" + Files.readString(dataLabels) + "\nChart.register(ChartDataLabels);</script>\n";
        String stubs = chartLibraries + """
                <script>
                window.matchMedia = window.matchMedia || (() => ({matches:false, addListener(){}, removeListener(){}}));
                const layer = {
                    addTo() { return this; },
                    bindTooltip(value) { window.__lastMapTooltip = value; return this; },
                    bindPopup(value) { window.__lastMapPopup = value; return this; }
                };
                const fakeMap = {
                    setView() { return this; },
                    fitBounds() { return this; },
                    invalidateSize() {},
                    remove() {}
                };
                window.L = {
                    map() { return fakeMap; },
                    tileLayer() { return layer; },
                    marker() { return layer; },
                    circleMarker() { return layer; }
                };
                </script>
                """;
        String rendered = html
                .replaceAll("(?is)<script\\s+src=\"https://[^\"]+\"\\s*></script>", "")
                .replace("<link rel=\"stylesheet\" href=\"https://unpkg.com/leaflet@1.9.4/dist/leaflet.css\">", "");
        String dashboardScripts = stubs + "<script>" + javascript + "</script>";
        if (rendered.contains("<script th:src=\"@{/js/dashboard.js}\"></script>")) {
            rendered = rendered.replace("<script th:src=\"@{/js/dashboard.js}\"></script>", dashboardScripts);
        } else if (rendered.contains("</body>")) {
            rendered = rendered.replace("</body>", dashboardScripts + "</body>");
        } else {
            rendered = rendered + dashboardScripts;
        }
        String evidence = """
                <script>
                document.addEventListener("DOMContentLoaded", () => {
                    setTimeout(() => {
                    const next = document.querySelector("[data-dashboard-page-next]");
                    next?.click();
                    const widgets = Array.from(document.querySelectorAll(".dashboard-widget"));
                    const byId = id => widgets.find(widget => widget.dataset.dashboardId === id);
                    const titleMarkup = document.querySelector(".page-title");
                    const table = byId('table<&"id');
                    const bar = byId("chart");
                    const map = byId("map");
                    const mapWidget = map;
                    const barCanvas = bar?.querySelector("canvas");
                    if (barCanvas && window.Chart && typeof Chart.getChart === "function") {
                        const barInstance = Chart.getChart(barCanvas);
                        if (barInstance) {
                            barCanvas.dataset.chartLabels = JSON.stringify(barInstance.data.labels || []);
                            barCanvas.dataset.chartValues = JSON.stringify(barInstance.data.datasets[0].data || []);
                        }
                    }
                    const mapTooltip = document.createElement("div");
                    mapTooltip.innerHTML = window.__lastMapTooltip || "";
                    document.querySelector(".dashboard-field[onmouseover]")?.dispatchEvent(
                        new MouseEvent("mouseover", {bubbles:true}));
                    const ev = {
                        pageTitles: Array.from(document.querySelectorAll("[data-dashboard-page] .page-title"))
                            .map(node => node.textContent.trim()),
                        visualizationTitles: Array.from(document.querySelectorAll(".dashboard-widget-header h3"))
                            .map(node => node.textContent.trim()),
                        titleMarkupChildren: titleMarkup?.querySelectorAll("*").length ?? -1,
                        tableCell: table?.querySelector("tbody td")?.textContent,
                        tableCellMarkupChildren: table?.querySelector("tbody td")?.querySelectorAll("*").length ?? -1,
                        kpiText: widgets.find(widget => widget.dataset.dashboardId === "kpi")?.querySelector("[data-dashboard-target]")?.textContent.trim(),
                        barLegendX: bar?.dataset.legendX,
                        barLegendTitle: bar?.dataset.legendTitle,
                        barHasInjectedHandler: bar?.hasAttribute("onmouseover") ?? true,
                        fieldHasInjectedHandler: document.querySelector(".dashboard-field[onmouseover]") !== null,
                        injectedCodeExecuted: window.__dashboardInjected === true,
                        barPrefix: bar?.dataset.valuePrefix,
                        barSuffix: bar?.dataset.valueSuffix,
                        chartLabel: bar?.querySelector("canvas")?.dataset.chartLabels
                            ? JSON.parse(bar.querySelector("canvas").dataset.chartLabels)[0] : null,
                        mapTooltip: mapTooltip.textContent,
                        mapPopupIsEscaped: (window.__lastMapPopup || "").includes("&lt;em&gt;"),
                        mapLegendTitle: map?.dataset.legendTitle
                    };
                    document.documentElement.dataset.browserEvidence =
                        btoa(unescape(encodeURIComponent(JSON.stringify(ev))));
                    }, 1500);
                });
                </script>
                """;
        assertTrue(rendered.contains("</main>"), "Generated Thymeleaf view has no main fragment close");
        rendered = rendered.replace("</main>", evidence + "</main>");
        return rendered;
    }

    private String renderThymeleaf(
            String template,
            DashboardGenerationModel dashboard,
            Map<String, Object> controllerModel) throws Exception {
        URLClassLoader loader = applicationClassLoader();
        try {
            Class<?> engineType = loader.loadClass("org.thymeleaf.spring6.SpringTemplateEngine");
            Class<?> resolverType = loader.loadClass("org.thymeleaf.templateresolver.StringTemplateResolver");
            Object resolver = resolverType.getConstructor().newInstance();
            resolverType.getMethod("setTemplateMode", String.class).invoke(resolver, "HTML");
            resolverType.getMethod("setCacheable", boolean.class).invoke(resolver, false);
            Object engine = engineType.getConstructor().newInstance();
            engineType.getMethod("setTemplateResolver",
                    loader.loadClass("org.thymeleaf.templateresolver.ITemplateResolver"))
                    .invoke(engine, resolver);

            Class<?> contextType = loader.loadClass("org.thymeleaf.context.Context");
            Object context = contextType.getConstructor(java.util.Locale.class).newInstance(java.util.Locale.ENGLISH);
            Map<String, Object> variables = new HashMap<>();
            variables.put("pageTitle", "Dashboard");
            variables.put("dashboardPages", controllerModel.get("dashboardPages"));
            variables.put("dashboardVisualizationIds", controllerModel.get("dashboardVisualizationIds"));
            variables.put("dashboardResults", controllerModel.get("dashboardResults"));
            variables.put("dashboardResultsByIndex", controllerModel.get("dashboardResultsByIndex"));
            contextType.getMethod("setVariables", Map.class).invoke(context, variables);
            Class<?> iContext = loader.loadClass("org.thymeleaf.context.IContext");
            Method process = engineType.getMethod("process", String.class, iContext);
            String templateWithoutWebContextAsset = template.replace(
                    "<script th:src=\"@{/js/dashboard.js}\"></script>", "");
            return (String) process.invoke(engine, templateWithoutWebContextAsset, context);
        } finally {
            loader.close();
        }
    }

    private Map<String, Object> browserResults() {
        return Map.of(
                "table<&\"id", Map.of("status", "SUCCESS", "rows", List.of(Map.of("clientAlias", RAW_VALUE))),
                "kpi", Map.of("status", "SUCCESS", "rows", List.of(Map.of("metricAlias", 150))),
                "chart", Map.of("status", "SUCCESS", "rows", List.of(Map.of(
                        "xAxis", "Clients & fournisseurs", "yAxis", 150))),
                "map", Map.of("status", "SUCCESS", "rows", List.of(Map.of(
                        "latitude", 48.8566, "longitude", 2.3522, "label", RAW_VALUE, "amount", 150))));
    }

    private List<?> resultsByIndex(List<String> visualizationIds, Map<String, ?> resultsById) {
        assertEquals(Set.copyOf(visualizationIds), resultsById.keySet(),
                "Every generated visualization ID must have exactly one test result");
        return visualizationIds.stream()
                .map(id -> {
                    Object result = resultsById.get(id);
                    assertNotNull(result, "Test results are missing visualization " + id);
                    return result;
                })
                .toList();
    }

    private void assertControllerEmptyJsonBlocks(String html) throws Exception {
        Pattern pattern = Pattern.compile(
                "(?s)<script\\s+type=\"application/json\"\\s+id=\"dashboard-data-([^\"]+)\"[^>]*>(.*?)</script>");
        Matcher matcher = pattern.matcher(html);
        int count = 0;
        ObjectMapper mapper = new ObjectMapper();
        while (matcher.find()) {
            var value = mapper.readTree(matcher.group(2).trim());
            assertEquals("EMPTY", value.path("status").asText());
            assertTrue(value.path("rows").isArray());
            assertEquals(0, value.path("rows").size());
            count++;
        }
        assertEquals(4, count, "Every controller result should render in its indexed JSON block");
    }

    private void assertDashboardJsonBlocks(String html) throws Exception {
        Pattern pattern = Pattern.compile(
                "(?s)<script\\s+type=\"application/json\"\\s+id=\"dashboard-data-([^\"]+)\"[^>]*>(.*?)</script>");
        Matcher matcher = pattern.matcher(html);
        Map<String, JsonExpected> expected = Map.of(
                "table<&\"id", new JsonExpected("clientAlias", RAW_VALUE),
                "kpi", new JsonExpected("EMPTY", null, null),
                "chart", new JsonExpected("ERROR", null, null),
                "map", new JsonExpected("label", RAW_VALUE));
        int count = 0;
        ObjectMapper mapper = new ObjectMapper();
        while (matcher.find()) {
            String id = decodeHtmlAttribute(matcher.group(1));
            JsonExpected expectedValue = expected.get(id);
            assertNotNull(expectedValue, "Unexpected Thymeleaf JSON script id " + id);
            String json = matcher.group(2).trim();
            assertFalse(json.contains("&amp;"), "JSON data must not be HTML-entity encoded");
            var value = mapper.readTree(json);
            assertEquals(expectedValue.status(), value.path("status").asText(),
                    "Rendered JSON was: " + json + "; script: " + matcher.group(0));
            if (expectedValue.status().equals("SUCCESS")) {
                assertEquals(expectedValue.value().toString(),
                        value.path("rows").get(0).path(expectedValue.alias()).asText(
                                expectedValue.value().toString()));
            } else {
                assertTrue(value.path("rows").isArray());
                assertEquals(0, value.path("rows").size());
            }
            if (expectedValue.status().equals("ERROR")) {
                assertEquals("QUERY_FAILED", value.path("errorCode").asText());
                assertEquals("test-correlation-id", value.path("correlationId").asText());
            }
            count++;
        }
        assertEquals(4, count, "Every visualization should have one Thymeleaf-rendered JSON result block");
    }

    private record JsonExpected(String status, String alias, Object value) {
        private JsonExpected(String alias, Object value) {
            this("SUCCESS", alias, value);
        }
    }

    private URLClassLoader applicationClassLoader() throws Exception {
        String classpath = generatedCompileClasspath();
        List<URL> urls = new ArrayList<>();
        for (String value : classpath.split(Pattern.quote(System.getProperty("path.separator")))) {
            if (!value.isBlank()) {
                urls.add(Path.of(value).toUri().toURL());
            }
        }
        urls.add(temporaryDirectory.resolve("generated-classes").toUri().toURL());
        return new URLClassLoader(urls.toArray(URL[]::new), Thread.currentThread().getContextClassLoader());
    }

    private String decodeHtmlAttribute(String value) {
        return value.replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&gt;", ">")
                .replace("&lt;", "<")
                .replace("&amp;", "&");
    }

    private String dashboardJavascript() throws Exception {
        FrameworkMVC framework = loadSpringMvcFramework();
        FilesEdit edit = framework.getDashboardFiles().stream()
                .filter(file -> "DashboardJavascript".equals(file.getFileType()))
                .findFirst().orElseThrow();
        Map<String, Object> values = Map.of(
                "destinationFolder", temporaryDirectory.toString(),
                "projectName", PROJECT_NAME,
                "groupLink", GROUP_LINK,
                "groupLinkPath", GROUP_LINK);
        ProjectGenerator.renderFilesEdits(List.of(edit), new HashMap<>(values));
        try (Stream<Path> paths = Files.walk(temporaryDirectory)) {
            Path file = paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().equals("dashboard.js"))
                    .findFirst().orElseThrow();
            return Files.readString(file);
        }
    }

    private void downloadPinnedLibrary(String address, Path target) throws Exception {
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
        HttpRequest request = HttpRequest.newBuilder(URI.create(address)).timeout(Duration.ofSeconds(30)).GET().build();
        HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(200, response.statusCode(), "Unable to download pinned chart library: " + address);
        assertTrue(response.body().length > 1000, "Pinned chart library is unexpectedly small: " + address);
        Files.write(target, response.body());
    }

    private Map<?, ?> runChromiumAndReadEvidence(Path htmlFile) throws Exception {
        String configured = System.getenv("GENESIS_CHROMIUM");
        String binary = configured == null || configured.isBlank() ? "google-chrome" : configured;
        Process check = new ProcessBuilder(binary, "--version").redirectErrorStream(true).start();
        Assumptions.assumeTrue(check.waitFor(10, TimeUnit.SECONDS) && check.exitValue() == 0,
                "Chromium binary is unavailable: " + binary);

        Process process = new ProcessBuilder(
                binary,
                "--headless",
                "--no-sandbox",
                "--disable-gpu",
                "--disable-dev-shm-usage",
                "--virtual-time-budget=8000",
                "--dump-dom",
                htmlFile.toUri().toString())
                .redirectErrorStream(true)
                .start();
        assertTrue(process.waitFor(25, TimeUnit.SECONDS),
                "Chromium did not finish dumping the generated Dashboard DOM");
        String dom = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, process.exitValue(), dom);
        Matcher evidence = Pattern.compile("data-browser-evidence=\"([^\"]+)\"").matcher(dom);
        assertTrue(evidence.find(), "Chromium did not produce DOM evidence:\n" + dom);
        byte[] decoded = Base64.getDecoder().decode(evidence.group(1));
        return new ObjectMapper().readValue(decoded, Map.class);
    }

    private FrameworkMVC loadSpringMvcFramework() throws IOException {
        FrameworkMVC framework = Arrays.stream(FileUtils.fromYaml(
                        FrameworkMVC[].class, Constantes.FRAMEWORK_MVC_YAML))
                .filter(candidate -> candidate.getId() == Constantes.Spring_MVC_ID)
                .findFirst().orElseThrow();
        framework.setFrameworkSecurities();
        framework.setFrameworkCaching();
        framework.setViewsTemplate();
        framework.setFrontendLayout(new FrontendLayout());
        framework.setProjectBranding(new ProjectBranding());
        return framework;
    }
}
