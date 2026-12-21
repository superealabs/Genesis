package dashboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.labs.genesis.config.Constantes;
import org.labs.genesis.config.langage.FilesEdit;
import org.labs.genesis.config.langage.FrameworkMVC;
import org.labs.genesis.config.langage.generator.project.ProjectGenerator;
import org.labs.genesis.config.langage.generator.project.ProjectMetadataProvider;
import org.labs.genesis.engine.GenesisTemplateEngine;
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
                    document.addEventListener("DOMContentLoaded", () => {
                      try {
                        const chartFor = id => Chart.getChart(document.querySelector('[data-dashboard-id="' + id + '"] canvas'));
                        const state = id => document.querySelector('[data-dashboard-id="' + id + '"]');
                        const pixels = chart => {
                            const ctx = chart.canvas.getContext("2d");
                            const data = ctx.getImageData(0, 0, chart.canvas.width, chart.canvas.height).data;
                            for (let i = 3; i < data.length; i += 4) if (data[i] !== 0) return true;
                            return false;
                        };
                        const pie = chartFor("pie-multi");
                        const chartData = pie.data.datasets[0].data;
                        const firstPercentageLabel = pie.config.options.plugins.datalabels.formatter(
                            chartData[0], { dataset: pie.data.datasets[0], chart: pie });
                        const tooltipLabel = pie.config.options.plugins.tooltip.callbacks.label({
                            parsed: chartData[0], dataset: pie.data.datasets[0] });
                        const originalPie = pie;
                        document.querySelector("[data-dashboard-page-next]").click();
                        const oneCategory = chartFor("donut-one");
                        document.documentElement.dataset.theme = "dark";
                        setTimeout(() => {
                          try {
                            const themedDonut = chartFor("donut-one");
                            const backButton = document.querySelector("[data-dashboard-page-previous]");
                            backButton.click();
                            setTimeout(() => {
                              try {
                                const nextPie = chartFor("pie-multi");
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
                            }, 300);
                          } catch (error) {
                            document.body.dataset.chartEvidence = btoa(unescape(encodeURIComponent(JSON.stringify({
                                runtimeErrors: window.__runtimeErrors,
                                diagnostic: error && error.stack ? error.stack : String(error)
                            }))));
                          }
                        }, 300);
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
