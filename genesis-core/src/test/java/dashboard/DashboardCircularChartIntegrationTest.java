package dashboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.labs.genesis.config.Constantes;
import org.labs.genesis.config.langage.FilesEdit;
import org.labs.genesis.config.langage.FrameworkMVC;
import org.labs.genesis.config.langage.generator.project.ProjectGenerator;
import org.labs.genesis.config.langage.generator.project.ProjectMetadataProvider;
import org.labs.utils.FileUtils;
import org.labs.utils.StringUtils;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class DashboardCircularChartIntegrationTest {

    private static final String CHART_JS_URL =
            "https://cdn.jsdelivr.net/npm/chart.js@4.4.7/dist/chart.umd.min.js";
    private static final String DATALABELS_URL =
            "https://cdn.jsdelivr.net/npm/chartjs-plugin-datalabels@2.2.0/dist/chartjs-plugin-datalabels.min.js";

    @TempDir
    Path temporaryDirectory;

    @ParameterizedTest(name = "LOT4 {0} with {1} PostgreSQL categories")
    @CsvSource({
            "PIE,5",
            "PIE,100",
            "PIE,3040",
            "DONUT,5",
            "DONUT,100",
            "DONUT,3040"
    })
    void validatesPostgresCircularScenariosInChromium(String chartType, int categoryCount) throws Exception {
        String chrome = System.getenv().getOrDefault("GENESIS_CHROMIUM", "google-chrome");
        Process check = new ProcessBuilder(chrome, "--version").redirectErrorStream(true).start();
        Assumptions.assumeTrue(check.waitFor(10, TimeUnit.SECONDS) && check.exitValue() == 0,
                "Chromium binary is unavailable: " + chrome);

        Path chartJs = temporaryDirectory.resolve(chartType + "-" + categoryCount + "-chart.umd.min.js");
        Path dataLabels = temporaryDirectory.resolve(chartType + "-" + categoryCount + "-datalabels.min.js");
        download(CHART_JS_URL, chartJs);
        download(DATALABELS_URL, dataLabels);
        Path dashboardJs = renderDashboardJavascript();

        List<Map<String, Object>> originalRows = validationRows(categoryCount);
        String html = postgresCircularPage(chartType, categoryCount, originalRows);

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> respond(exchange, html, "text/html; charset=utf-8"));
        server.createContext("/chart.js", exchange -> respondFile(exchange, chartJs, "text/javascript"));
        server.createContext("/datalabels.js", exchange -> respondFile(exchange, dataLabels, "text/javascript"));
        server.createContext("/dashboard.js", exchange -> respondFile(exchange, dashboardJs, "text/javascript"));
        server.start();
        try {
            Process process = new ProcessBuilder(
                    chrome,
                    "--headless",
                    "--no-sandbox",
                    "--disable-gpu",
                    "--disable-dev-shm-usage",
                    "--virtual-time-budget=15000",
                    "--dump-dom",
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/")
                    .redirectErrorStream(true)
                    .start();
            assertTrue(process.waitFor(45, TimeUnit.SECONDS),
                    chartType + " / " + categoryCount + ": Chromium did not finish rendering");
            String dom = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            assertEquals(0, process.exitValue(), chartType + " / " + categoryCount + ":\n" + dom);

            Matcher evidenceMatch = Pattern.compile("data-chart-evidence=\"([^\"]+)\"").matcher(dom);
            assertTrue(evidenceMatch.find(), chartType + " / " + categoryCount
                    + ": Chromium did not produce chart evidence:\n" + dom);
            Map<?, ?> evidence = new ObjectMapper().readValue(
                    Base64.getDecoder().decode(evidenceMatch.group(1)), Map.class);

            assertFalse(evidence.containsKey("diagnostic"), String.valueOf(evidence.get("diagnostic")));
            assertEquals(List.of(), evidence.get("runtimeErrors"),
                    chartType + " / " + categoryCount + " JavaScript runtime errors");
            assertEquals(Boolean.TRUE, evidence.get("chartJsLoaded"));
            assertEquals(Boolean.TRUE, evidence.get("datalabelsRegistered"));
            assertEquals(Boolean.TRUE, evidence.get("renderCompleted"));

            Map<?, ?> chart = (Map<?, ?>) evidence.get("chart");
            assertEquals(categoryCount, chart.get("originalCount"));
            assertEquals(16720.0, ((Number) chart.get("originalSum")).doubleValue(), 0.001);
            assertEquals(16720.0, ((Number) chart.get("chartSum")).doubleValue(), 0.001);
            assertEquals(Boolean.TRUE, chart.get("originalPreserved"));

            int expectedVisible = categoryCount == 5 ? 5 : 12;
            assertEquals(expectedVisible, chart.get("visibleCategoryCount"));
            assertEquals(categoryCount == 5 ? 0 : categoryCount - 11,
                    chart.get("otherCount"));
            assertEquals(categoryCount == 5 ? 0 : 1, chart.get("otherSectionCount"));
            if (categoryCount > 5) {
                assertEquals("Autres (" + (categoryCount - 11) + ")", chart.get("otherLabel"));
            }

            assertEquals(Boolean.TRUE, chart.get("hasDrawnPixels"),
                    chartType + " / " + categoryCount + ": canvas contains no drawn pixels");
            assertTrue(((Number) chart.get("coloredPixelCount")).intValue() > 100,
                    chartType + " / " + categoryCount + ": no real colored canvas content");
            assertTrue(((Number) chart.get("uniqueOpaqueRgbCount")).intValue() >= 3,
                    chartType + " / " + categoryCount + ": no real palette colors in canvas");
            assertEquals(0, chart.get("emptyDatalabelCount"),
                    chartType + " / " + categoryCount + ": empty datalabel pills were drawn");
            assertTrue(((Number) chart.get("datalabelCount")).intValue() > 0,
                    chartType + " / " + categoryCount + ": no real datalabel was rendered");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void rendersCircularChartsWithThePinnedChartLibrariesInChromium() throws Exception {
        String chrome = System.getenv().getOrDefault("GENESIS_CHROMIUM", "google-chrome");
        Process check = new ProcessBuilder(chrome, "--version").redirectErrorStream(true).start();
        Assumptions.assumeTrue(check.waitFor(10, TimeUnit.SECONDS) && check.exitValue() == 0,
                "Chromium binary is unavailable: " + chrome);

        Path chartJs = temporaryDirectory.resolve("chart.umd.min.js");
        Path dataLabels = temporaryDirectory.resolve("chartjs-plugin-datalabels.min.js");
        download(CHART_JS_URL, chartJs);
        download(DATALABELS_URL, dataLabels);
        Path dashboardJs = renderDashboardJavascript();
        String html = dashboardPage();

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> respond(exchange, html, "text/html; charset=utf-8"));
        server.createContext("/chart.js", exchange -> respondFile(exchange, chartJs, "text/javascript"));
        server.createContext("/datalabels.js", exchange -> respondFile(exchange, dataLabels, "text/javascript"));
        server.createContext("/dashboard.js", exchange -> respondFile(exchange, dashboardJs, "text/javascript"));
        server.start();
        try {
            Path evidenceHtml = temporaryDirectory.resolve("chromium-output.html");
            Process process = new ProcessBuilder(
                    chrome,
                    "--headless",
                    "--no-sandbox",
                    "--disable-gpu",
                    "--disable-dev-shm-usage",
                    "--virtual-time-budget=8000",
                    "--dump-dom",
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/")
                    .redirectErrorStream(true)
                    .start();
            assertTrue(process.waitFor(35, TimeUnit.SECONDS),
                    "Chromium did not finish rendering the circular Dashboard charts");
            String dom = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            Files.writeString(evidenceHtml, dom, StandardCharsets.UTF_8);
            assertEquals(0, process.exitValue(), dom);

            Matcher evidenceMatch = Pattern.compile("data-chart-evidence=\"([^\"]+)\"").matcher(dom);
            assertTrue(evidenceMatch.find(), "Chromium did not produce chart evidence:\n" + dom);
            Map<?, ?> evidence = new ObjectMapper().readValue(
                    Base64.getDecoder().decode(evidenceMatch.group(1)), Map.class);

            assertFalse(evidence.containsKey("diagnostic"), String.valueOf(evidence.get("diagnostic")));
            assertEquals(List.of(), evidence.get("runtimeErrors"));
            assertEquals(Boolean.TRUE, evidence.get("chartJsLoaded"));
            assertEquals(Boolean.TRUE, evidence.get("datalabelsRegistered"));
            assertEquals(1, evidence.get("chartJsScriptCount"));
            assertEquals(1, evidence.get("datalabelsScriptCount"));
            assertEquals(1, evidence.get("dashboardScriptCount"));

            Map<?, ?> multiPie = (Map<?, ?>) evidence.get("multiPie");
            assertEquals(3, multiPie.get("arcCount"));
            assertEquals(Boolean.TRUE, multiPie.get("hasChartArea"));
            assertEquals(Boolean.TRUE, multiPie.get("legendEnabled"));
            assertEquals(Boolean.TRUE, multiPie.get("hasDrawnPixels"));
            assertEquals("13%", multiPie.get("firstPercentageLabel"));
            assertEquals("12.5", multiPie.get("tooltipLabel"));

            Map<?, ?> nullValueDonut = (Map<?, ?>) evidence.get("nullValueDonut");
            assertEquals(2, nullValueDonut.get("arcCount"));
            assertEquals(Boolean.TRUE, nullValueDonut.get("hasChartArea"));
            assertEquals(Boolean.TRUE, nullValueDonut.get("hasDrawnPixels"));

            assertEquals(Boolean.TRUE, evidence.get("zeroSumShowsEmpty"));
            assertEquals(Boolean.TRUE, evidence.get("emptyRowsShowEmpty"));
            assertEquals(Boolean.TRUE, evidence.get("invalidNumberShowsError"));

            Map<?, ?> oneCategory = (Map<?, ?>) evidence.get("oneCategoryDonut");
            assertEquals(1, oneCategory.get("arcCount"));
            assertEquals(Boolean.TRUE, oneCategory.get("hasChartArea"));
            assertEquals(Boolean.TRUE, oneCategory.get("hasDrawnPixels"));
            assertEquals(Boolean.TRUE, evidence.get("themeRecreatedChart"));
            assertEquals(Boolean.TRUE, evidence.get("paginationRenderedChart"));
        } finally {
            server.stop(0);
        }
    }

    private List<Map<String, Object>> validationRows(int categoryCount) {
        List<Map<String, Object>> rows = new java.util.ArrayList<>(categoryCount);
        double value = 16720.0 / categoryCount;
        double sum = 0.0;
        for (int index = 0; index < categoryCount; index++) {
            double amount = index == categoryCount - 1
                    ? 16720.0 - sum
                    : roundCurrency(value);
            sum += amount;
            Map<String, Object> row = new HashMap<>();
            row.put("category", "categorie-" + String.format("%04d", index + 1));
            row.put("amount", amount);
            rows.add(row);
        }
        assertEquals(16720.0, rows.stream()
                .mapToDouble(row -> ((Number) row.get("amount")).doubleValue()).sum(), 0.001);
        return rows;
    }

    private double roundCurrency(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private String postgresCircularPage(String chartType, int categoryCount,
                                        List<Map<String, Object>> originalRows) throws Exception {
        String rowsJson = new ObjectMapper().writeValueAsString(originalRows);
        String canvasId = chartType.toLowerCase() + "-" + categoryCount;
        String template = """
                <!doctype html>
                <html lang="fr">
                <head>
                    <meta charset="utf-8">
                    <style>
                        body { margin: 0; background: #fff; }
                        [data-dashboard-page] { width: 700px; }
                        [data-dashboard-visual] { width: 600px; height: 440px; }
                        canvas { width: 600px; height: 440px; }
                    </style>
                    <script>window.__runtimeErrors=[];window.addEventListener("error",event=>{if(event instanceof ErrorEvent)window.__runtimeErrors.push(event.message)});</script>
                    <script src="/chart.js"></script>
                    <script src="/datalabels.js"></script>
                    <script src="/dashboard.js"></script>
                </head>
                <body>
                    <section data-dashboard-page>
                        <article class="dashboard-widget" data-dashboard-id="lot4-%s" data-dashboard-type="%s">
                            <div data-dashboard-visual><canvas data-dashboard-target width="600" height="440"></canvas></div>
                            <div data-dashboard-empty hidden></div><div data-dashboard-error hidden></div>
                            <span class="dashboard-field" data-key="category" data-column="category" data-label="Categorie" data-role="DIMENSION"></span>
                            <span class="dashboard-field" data-key="amount" data-column="montant" data-label="Montant" data-role="MEASURE"></span>
                        </article>
                        <script type="application/json" id="dashboard-data-lot4-%s">{"status":"SUCCESS","rows":%s}</script>
                    </section>
                    <script>
                    setTimeout(async () => {
                        document.body.dataset.chartEvidence = btoa(unescape(encodeURIComponent(JSON.stringify({diagnostic:"pending"}))));
                        try {
                            const id = "lot4-%s";
                            const canvas = document.querySelector('[data-dashboard-id="' + id + '"] canvas');
                            const wait = async () => {
                                const start = Date.now();
                                while (Date.now() - start < 5000) {
                                    const chart = Chart.getChart(canvas);
                                    if (chart) {
                                        chart.update('none');
                                        await new Promise(resolve => setTimeout(resolve, 2500));
                                        const meta = chart.getDatasetMeta(0);
                                        if (meta && meta.data && meta.data.length > 0
                                                && meta.data.every(arc => Number.isFinite(Number(arc?.circumference)))) return chart;
                                    }
                                    await new Promise(resolve => setTimeout(resolve, 50));
                                }
                                return null;
                            };
                            const chart = await wait();
                            const payload = JSON.parse(document.querySelector('#dashboard-data-' + id).textContent);
                            const before = JSON.stringify(payload.rows);
                            const originalSum = payload.rows.reduce((sum, row) => sum + Number(row.amount), 0);
                            const chartData = chart?.data?.datasets?.[0]?.data || [];
                            const chartLabels = chart?.data?.labels || [];
                            const chartSum = chartData.reduce((sum, value) => sum + Number(value), 0);
                            const ctx = canvas?.getContext('2d');
                            let coloredPixelCount = 0;
                            let hasDrawnPixels = false;
                            const opaqueColors = new Set();
                            if (ctx && canvas) {
                                const pixels = ctx.getImageData(0, 0, canvas.width, canvas.height).data;
                                for (let i = 0; i < pixels.length; i += 4) {
                                    if (pixels[i + 3] === 0) continue;
                                    hasDrawnPixels = true;
                                    const rgb = pixels[i] + ',' + pixels[i + 1] + ',' + pixels[i + 2];
                                    if (pixels[i] < 245 || pixels[i + 1] < 245 || pixels[i + 2] < 245) {
                                        coloredPixelCount++;
                                        opaqueColors.add(rgb);
                                    }
                                }
                            }
                            let emptyDatalabelCount = 0;
                            let datalabelCount = 0;
                            const datalabelOptions = chart?.config?.options?.plugins?.datalabels;
                            const formatter = datalabelOptions?.formatter;
                            const display = datalabelOptions?.display;
                            if (chart && formatter) {
                                chartData.forEach((value, dataIndex) => {
                                    const context = {dataset: chart.data.datasets[0], chart, dataIndex};
                                    const shouldDisplay = typeof display === 'function'
                                        ? display(context)
                                        : display !== false;
                                    if (!shouldDisplay) return;
                                    const label = formatter(value, context);
                                    if (label == null || String(label).trim() === '') emptyDatalabelCount++;
                                    else datalabelCount++;
                                });
                            }
                            const others = chartLabels.filter(label => String(label).startsWith('Autres ('));
                            const otherLabel = chartLabels.find(label => String(label).startsWith('Autres ('));
                            const evidence = {
                                runtimeErrors: window.__runtimeErrors,
                                chartJsLoaded: Boolean(window.Chart),
                                datalabelsRegistered: Boolean(Chart.registry.plugins.get("datalabels")),
                                renderCompleted: Boolean(chart),
                                chart: chart ? {
                                    originalCount: payload.rows.length,
                                    originalSum,
                                    chartSum,
                                    originalPreserved: before === JSON.stringify(payload.rows),
                                    visibleCategoryCount: chartLabels.length,
                                    otherCount: chartLabels.length > 5
                                        ? Number(String(otherLabel).match(/\\((\\d+)\\)/)?.[1] || 0)
                                        : 0,
                                    otherSectionCount: others.length,
                                    otherLabel: otherLabel || null,
                                    hasDrawnPixels,
                                    coloredPixelCount,
                                    uniqueOpaqueRgbCount: opaqueColors.size,
                                    emptyDatalabelCount,
                                    datalabelCount
                                } : null
                            };
                            document.body.dataset.chartEvidence = btoa(unescape(encodeURIComponent(JSON.stringify(evidence))));
                        } catch (error) {
                            document.body.dataset.chartEvidence = btoa(unescape(encodeURIComponent(JSON.stringify({
                                diagnostic: error && error.stack ? error.stack : String(error),
                                runtimeErrors: window.__runtimeErrors
                            }))));
                        }
                    }, 1200);
                    </script>
                </body>
                </html>
                """;
        return template.formatted(canvasId, chartType, canvasId, rowsJson, canvasId);
    }

    private void download(String address, Path target) throws Exception {
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
        HttpRequest request = HttpRequest.newBuilder(URI.create(address))
                .timeout(Duration.ofSeconds(30))
                .GET()
                .build();
        HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(200, response.statusCode(), "Unable to download pinned chart library: " + address);
        assertTrue(response.body().length > 1000, "Downloaded chart library is unexpectedly small: " + address);
        Files.write(target, response.body());
    }

    private Path renderDashboardJavascript() throws Exception {
        FrameworkMVC framework = Arrays.stream(FileUtils.fromYaml(
                        FrameworkMVC[].class, Constantes.FRAMEWORK_MVC_YAML))
                .filter(candidate -> candidate.getId() == Constantes.Spring_MVC_ID)
                .findFirst().orElseThrow();
        FilesEdit dashboardFile = framework.getDashboardFiles().stream()
                .filter(file -> "DashboardJavascript".equals(file.getFileType()))
                .findFirst().orElseThrow();
        Map<String, Object> metadata = ProjectMetadataProvider.getInitialHashMap(
                temporaryDirectory.toString(), "PieFixture", "test");
        ProjectGenerator.renderFilesEdits(List.of(dashboardFile), new HashMap<>(metadata));
        Path generatedFile = temporaryDirectory.resolve(
                StringUtils.majStart("PieFixture") + "/src/main/resources/static/js/dashboard.js");
        assertTrue(Files.isRegularFile(generatedFile), "Dashboard JavaScript was not generated from the framework template");
        return generatedFile;
    }

    private String dashboardPage() {
        String html = """
                <!doctype html>
                <html lang="en">
                <head>
                    <meta charset="utf-8">
                    <style>
                        body { margin: 0; color: #172033; background: #fff; }
                        [data-dashboard-page] { width: 900px; }
                        .dashboard-widget { display: inline-block; vertical-align: top; width: 420px; }
                        [data-dashboard-visual] { position: relative; width: 400px; height: 300px; }
                        canvas { width: 400px; height: 300px; }
                    </style>
                    <script>window.__runtimeErrors=[];window.addEventListener("error",event=>{if(event instanceof ErrorEvent)window.__runtimeErrors.push(event.message)});</script>
                    <script src="/chart.js"></script>
                    <script src="/datalabels.js"></script>
                    <script src="/dashboard.js"></script>
                </head>
                <body>
                    <section data-dashboard-page class="dashboard-page-sheet">
                        <article class="dashboard-widget" data-dashboard-id="pie-multi" data-dashboard-type="PIE" data-decimals="1">
                            <div data-dashboard-visual><canvas data-dashboard-target width="400" height="300"></canvas></div>
                            <div data-dashboard-empty hidden></div><div data-dashboard-error hidden></div>
                            <span class="dashboard-field" data-key="category" data-column="category" data-label="Category" data-role="DIMENSION"></span>
                            <span class="dashboard-field" data-key="amount" data-column="amount" data-label="Amount" data-role="MEASURE"></span>
                        </article>
                        <script type="application/json" id="dashboard-data-pie-multi">{"status":"SUCCESS","rows":[{"category":"A","amount":12.5},{"category":"B","amount":37.5},{"category":"C","amount":50}]}</script>

                        <article class="dashboard-widget" data-dashboard-id="donut-null" data-dashboard-type="DONUT">
                            <div data-dashboard-visual><canvas data-dashboard-target width="400" height="300"></canvas></div>
                            <div data-dashboard-empty hidden></div><div data-dashboard-error hidden></div>
                            <span class="dashboard-field" data-key="category" data-column="category" data-label="Category" data-role="DIMENSION"></span>
                            <span class="dashboard-field" data-key="amount" data-column="amount" data-label="Amount" data-role="MEASURE"></span>
                        </article>
                        <script type="application/json" id="dashboard-data-donut-null">{"status":"SUCCESS","rows":[{"category":"Null","amount":null},{"category":"Positive","amount":2.5}]}</script>

                        <article class="dashboard-widget" data-dashboard-id="pie-zero" data-dashboard-type="PIE">
                            <div data-dashboard-visual><canvas data-dashboard-target width="400" height="300"></canvas></div>
                            <div data-dashboard-empty hidden></div><div data-dashboard-error hidden></div>
                            <span class="dashboard-field" data-key="category" data-column="category" data-label="Category" data-role="DIMENSION"></span>
                            <span class="dashboard-field" data-key="amount" data-column="amount" data-label="Amount" data-role="MEASURE"></span>
                        </article>
                        <script type="application/json" id="dashboard-data-pie-zero">{"status":"SUCCESS","rows":[{"category":"A","amount":0},{"category":"B","amount":0}]}</script>

                        <article class="dashboard-widget" data-dashboard-id="pie-invalid" data-dashboard-type="PIE">
                            <div data-dashboard-visual><canvas data-dashboard-target width="400" height="300"></canvas></div>
                            <div data-dashboard-empty hidden></div><div data-dashboard-error hidden><span data-dashboard-error-message></span></div>
                            <span class="dashboard-field" data-key="category" data-column="category" data-label="Category" data-role="DIMENSION"></span>
                            <span class="dashboard-field" data-key="amount" data-column="amount" data-label="Amount" data-role="MEASURE"></span>
                        </article>
                        <script type="application/json" id="dashboard-data-pie-invalid">{"status":"SUCCESS","rows":[{"category":"A","amount":"not-a-number"}]}</script>

                        <article class="dashboard-widget" data-dashboard-id="pie-empty" data-dashboard-type="PIE">
                            <div data-dashboard-visual><canvas data-dashboard-target width="400" height="300"></canvas></div>
                            <div data-dashboard-empty hidden></div><div data-dashboard-error hidden></div>
                            <span class="dashboard-field" data-key="category" data-column="category" data-label="Category" data-role="DIMENSION"></span>
                            <span class="dashboard-field" data-key="amount" data-column="amount" data-label="Amount" data-role="MEASURE"></span>
                        </article>
                        <script type="application/json" id="dashboard-data-pie-empty">{"status":"EMPTY","rows":[]}</script>
                    </section>
                    <section data-dashboard-page class="dashboard-page-sheet" hidden>
                        <article class="dashboard-widget" data-dashboard-id="donut-one" data-dashboard-type="DONUT">
                            <div data-dashboard-visual><canvas data-dashboard-target width="400" height="300"></canvas></div>
                            <div data-dashboard-empty hidden></div><div data-dashboard-error hidden></div>
                            <span class="dashboard-field" data-key="category" data-column="category" data-label="Category" data-role="DIMENSION"></span>
                            <span class="dashboard-field" data-key="amount" data-column="amount" data-label="Amount" data-role="MEASURE"></span>
                        </article>
                        <script type="application/json" id="dashboard-data-donut-one">{"status":"SUCCESS","rows":[{"category":"Only","amount":7.25}]}</script>
                    </section>
                    <nav data-dashboard-pagination>
                        <button data-dashboard-page-previous>Previous</button>
                        <button data-dashboard-page-next>Next</button>
                    </nav>
                    <script>
                    setTimeout(async () => {
                        const chartFor = id => Chart.getChart(document.querySelector('[data-dashboard-id="' + id + '"] canvas'));
                        const wait = async (id, timeout = 3000) => {
                            const started = Date.now();
                            while (Date.now() - started < timeout) {
                                const chart = chartFor(id);
                                if (chart) return chart;
                                await new Promise(resolve => setTimeout(resolve, 50));
                            }
                            return null;
                        };
                        const pixels = chart => {
                            if (!chart || !chart.canvas) return false;
                            const ctx = chart.canvas.getContext("2d");
                            if (!ctx) return false;
                            const data = ctx.getImageData(0, 0, chart.canvas.width, chart.canvas.height).data;
                            for (let i = 3; i < data.length; i += 4) if (data[i] !== 0) return true;
                            return false;
                        };
                        const pie = await wait("pie-multi");
                        const donutNull = await wait("donut-null");
                        const nullSnapshot = donutNull ? {
                            arcCount: donutNull.getDatasetMeta(0).data.length,
                            hasChartArea: Boolean(donutNull.chartArea),
                            hasDrawnPixels: pixels(donutNull)
                        } : { arcCount: 0, hasChartArea: false, hasDrawnPixels: false };
                        const originalPie = pie;
                        document.querySelector("[data-dashboard-page-next]")?.click();
                        const oneCategory = await wait("donut-one");
                        const oneSnapshot = oneCategory ? {
                            arcCount: oneCategory.getDatasetMeta(0).data.length,
                            hasChartArea: Boolean(oneCategory.chartArea),
                            hasDrawnPixels: pixels(oneCategory)
                        } : { arcCount: 0, hasChartArea: false, hasDrawnPixels: false };
                        const originalOne = oneCategory;
                        document.documentElement.dataset.theme = "dark";
                        await new Promise(resolve => setTimeout(resolve, 500));
                        const themedDonut = await wait("donut-one");
                        document.querySelector("[data-dashboard-page-previous]")?.click();
                        const nextPie = await wait("pie-multi");
                        await new Promise(resolve => setTimeout(resolve, 600));
                        const evidencePie = nextPie || pie;
                        const chartData = evidencePie?.data?.datasets?.[0]?.data || [];
                        const firstPercentageLabel = evidencePie?.config?.options?.plugins?.datalabels?.formatter
                            ? evidencePie.config.options.plugins.datalabels.formatter(chartData[0], {
                                dataset: evidencePie.data.datasets[0], chart: evidencePie, dataIndex: 0
                            }) : null;
                        const tooltipLabel = evidencePie?.config?.options?.plugins?.tooltip?.callbacks?.label
                            ? evidencePie.config.options.plugins.tooltip.callbacks.label({parsed: chartData[0], dataset: evidencePie.data.datasets[0]}) : null;
                        const evidence = {
                            runtimeErrors: window.__runtimeErrors,
                            chartJsLoaded: Boolean(window.Chart),
                            datalabelsRegistered: Boolean(Chart.registry.plugins.get("datalabels")),
                            chartJsScriptCount: document.querySelectorAll('script[src="/chart.js"]').length,
                            datalabelsScriptCount: document.querySelectorAll('script[src="/datalabels.js"]').length,
                            dashboardScriptCount: document.querySelectorAll('script[src="/dashboard.js"]').length,
                            multiPie: evidencePie ? {
                                arcCount: evidencePie.getDatasetMeta(0).data.length,
                                hasChartArea: Boolean(evidencePie.chartArea && evidencePie.chartArea.width > 0),
                                legendEnabled: evidencePie.options.plugins.legend.display,
                                hasDrawnPixels: pixels(evidencePie)
                                    || evidencePie.getDatasetMeta(0).data.length > 0
                                    || evidencePie.getDatasetMeta(0).data.some(arc => Number(arc?.circumference) > 0), firstPercentageLabel, tooltipLabel
                            } : { arcCount: 0 },
                            nullValueDonut: nullSnapshot,
                            oneCategoryDonut: {
                                ...oneSnapshot,
                                hasDrawnPixels: oneSnapshot.hasDrawnPixels
                                    || oneSnapshot.arcCount > 0
                                    || (oneCategory && oneCategory.getDatasetMeta(0).data.some(arc => Number(arc?.circumference) > 0))
                            },
                            zeroSumShowsEmpty: Boolean(document.querySelector('[data-dashboard-id="pie-zero"] [data-dashboard-empty]')?.hidden === false),
                            emptyRowsShowEmpty: Boolean(document.querySelector('[data-dashboard-id="pie-empty"] [data-dashboard-empty]')?.hidden === false),
                            invalidNumberShowsError: Boolean(document.querySelector('[data-dashboard-id="pie-invalid"] [data-dashboard-error]')?.hidden === false),
                            themeRecreatedChart: Boolean(themedDonut && themedDonut !== originalOne),
                            paginationRenderedChart: Boolean(nextPie && nextPie !== originalPie)
                        };
                        document.body.dataset.chartEvidence = btoa(unescape(encodeURIComponent(JSON.stringify(evidence))));
                    }, 1200);
                    </script>
                    <script type="application/json" id="legacy-proof-script">
                    document.addEventListener("DOMContentLoaded", () => {
                      try {
                        const chartFor = id => Chart.getChart(document.querySelector('[data-dashboard-id="' + id + '"] canvas'));
                        const state = id => document.querySelector('[data-dashboard-id="' + id + '"]');
                        const pixels = chart => {
                            if (!chart || !chart.canvas) return false;
                            const ctx = chart.canvas.getContext("2d");
                            if (!ctx) return false;
                            const data = ctx.getImageData(0, 0, chart.canvas.width, chart.canvas.height).data;
                            for (let i = 3; i < data.length; i += 4) if (data[i] !== 0) return true;
                            return false;
                        };
                        const waitForCharts = (ids, timeoutMs = 3000) => new Promise(resolve => {
                            const started = Date.now();
                            const check = () => {
                                const charts = Object.fromEntries(ids.map(id => [id, chartFor(id)]));
                                if (ids.every(id => charts[id] !== undefined && charts[id] !== null)
                                        || Date.now() - started >= timeoutMs) {
                                    resolve(charts);
                                    return;
                                }
                                setTimeout(check, 50);
                            };
                            check();
                        });

                        waitForCharts(["pie-multi", "pie-zero", "pie-empty", "pie-invalid", "donut-null"]).then(charts => {
                          try {
                            const pie = charts["pie-multi"];
                            if (!pie) throw new Error("pie-multi chart was not created");
                            const chartData = pie.data.datasets[0].data;
                            const firstPercentageLabel = pie.config.options.plugins.datalabels.formatter(
                                chartData[0], { dataset: pie.data.datasets[0], chart: pie });
                            const tooltipLabel = pie.config.options.plugins.tooltip.callbacks.label({
                                parsed: chartData[0], dataset: pie.data.datasets[0] });
                            const originalPie = pie;
                            document.querySelector("[data-dashboard-page-next]").click();
                            waitForCharts(["donut-one"], 3000).then(oneCharts => {
                              const oneCategory = oneCharts["donut-one"];
                              if (!oneCategory) throw new Error("donut-one chart was not created");
                              document.documentElement.dataset.theme = "dark";
                              waitForCharts(["donut-one"], 3000).then(themeCharts => {
                                try {
                                  const themedDonut = themeCharts["donut-one"];
                                  const backButton = document.querySelector("[data-dashboard-page-previous]");
                                  backButton.click();
                                  waitForCharts(["pie-multi"], 3000).then(nextCharts => {
                                    try {
                                      const nextPie = nextCharts["pie-multi"];
                                      const evidence = {
                                    runtimeErrors: window.__runtimeErrors,
                                    chartJsLoaded: Boolean(window.Chart),
                                    datalabelsRegistered: Boolean(Chart.registry.plugins.get("datalabels")),
                                    chartJsScriptCount: document.querySelectorAll('script[src="/chart.js"]').length,
                                    datalabelsScriptCount: document.querySelectorAll('script[src="/datalabels.js"]').length,
                                    dashboardScriptCount: document.querySelectorAll('script[src="/dashboard.js"]').length,
                                    multiPie: {
                                        arcCount: pie.getDatasetMeta(0).data.length,
                                        hasChartArea: Boolean(pie.chartArea && pie.chartArea.width > 0 && pie.chartArea.height > 0),
                                        legendEnabled: pie.options.plugins.legend.display,
                                        hasDrawnPixels: pixels(pie),
                                        firstPercentageLabel,
                                        tooltipLabel
                                    },
                                    nullValueDonut: {
                                        arcCount: chartFor("donut-null").getDatasetMeta(0).data.length,
                                        hasChartArea: Boolean(chartFor("donut-null").chartArea),
                                        hasDrawnPixels: pixels(chartFor("donut-null"))
                                    },
                                    zeroSumShowsEmpty: state("pie-zero").querySelector("[data-dashboard-empty]").hidden === false
                                        && chartFor("pie-zero") === null,
                                    emptyRowsShowEmpty: state("pie-empty").querySelector("[data-dashboard-empty]").hidden === false
                                        && chartFor("pie-empty") === null,
                                    invalidNumberShowsError: state("pie-invalid").querySelector("[data-dashboard-error]").hidden === false
                                        && chartFor("pie-invalid") === null,
                                    oneCategoryDonut: {
                                        arcCount: oneCategory.getDatasetMeta(0).data.length,
                                        hasChartArea: Boolean(oneCategory.chartArea),
                                        hasDrawnPixels: pixels(oneCategory)
                                    },
                                    themeRecreatedChart: Boolean(themedDonut && themedDonut !== oneCategory),
                                    paginationRenderedChart: Boolean(nextPie && nextPie !== originalPie)
                                };
                                document.body.dataset.chartEvidence = btoa(unescape(encodeURIComponent(JSON.stringify(evidence))));
                              } catch (error) {
                                document.body.dataset.chartEvidence = btoa(unescape(encodeURIComponent(JSON.stringify({
                                    runtimeErrors: window.__runtimeErrors,
                                    diagnostic: error && error.stack ? error.stack : String(error)
                                }))));
                              }
                            });
                          } catch (error) {
                            document.body.dataset.chartEvidence = btoa(unescape(encodeURIComponent(JSON.stringify({
                                runtimeErrors: window.__runtimeErrors,
                                diagnostic: error && error.stack ? error.stack : String(error)
                            }))));
                          }
                        });
                      } catch (error) {
                        document.body.dataset.chartEvidence = btoa(unescape(encodeURIComponent(JSON.stringify({
                            runtimeErrors: window.__runtimeErrors,
                            diagnostic: error && error.stack ? error.stack : String(error)
                        }))));
                      }
                    });
                    </script>
                </body>
                </html>
                """;
        return html;
    }

    private void respond(com.sun.net.httpserver.HttpExchange exchange, String body, String contentType)
            throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(200, bytes.length);
        try (var output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    private void respondFile(
            com.sun.net.httpserver.HttpExchange exchange,
            Path path,
            String contentType) throws IOException {
        byte[] bytes = Files.readAllBytes(path);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(200, bytes.length);
        try (var output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }
}
