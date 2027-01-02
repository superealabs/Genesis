package dashboard;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.labs.genesis.config.Constantes;
import org.labs.genesis.config.langage.FilesEdit;
import org.labs.genesis.config.langage.FrameworkMVC;
import org.labs.genesis.config.langage.generator.project.ProjectGenerator;
import org.labs.genesis.dashboard.generation.model.DashboardGenerationModel;
import org.labs.genesis.dashboard.generation.model.DashboardPageGenerationModel;
import org.labs.genesis.dashboard.generation.model.DashboardVisualizationGenerationModel;
import org.labs.genesis.dashboard.model.DashboardDataSource;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardFieldRole;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardLogicalOperator;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardSourceType;
import org.labs.genesis.dashboard.model.DashboardEnums.DashboardVisualizationType;
import org.labs.genesis.dashboard.model.DashboardEnums.StatisticType;
import org.labs.genesis.dashboard.model.DashboardFilter;
import org.labs.genesis.dashboard.model.DashboardFilterGroup;
import org.labs.genesis.dashboard.query.DashboardQueryPlan;
import org.labs.genesis.dashboard.query.DashboardQuerySelection;
import org.labs.genesis.dashboard.query.DashboardSelectionAliases;
import org.labs.genesis.dashboard.query.DashboardStatisticExpression;
import org.labs.genesis.dashboard.technology.springmvc.metadata.SpringMvcDashboardMetadataProvider;
import org.labs.utils.FileUtils;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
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
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "GENESIS_TEST_POSTGRES_URL", matches = ".+")
class DashboardGeneratedJpaBindingTest {
    private static final String BOOT_VERSION = "3.3.6";
    private static final String HIBERNATE_VERSION = "6.5.3.Final";

    @TempDir
    Path temporaryDirectory;

    private Connection connection;
    private String schema;

    @Test
    void generatedDashboardServiceBindsTypedParametersThroughHibernateOnIssue4() throws Exception {
        String url = System.getenv("GENESIS_TEST_POSTGRES_URL");
        assertTrue(url.matches("jdbc:postgresql:.*/genesis_pr323_validation(?:\\?.*)?"),
                "Generated JPA tests may only connect to genesis_pr323_validation");
        connection = DriverManager.getConnection(url, System.getenv("GENESIS_TEST_POSTGRES_USER"),
                System.getenv("GENESIS_TEST_POSTGRES_PASSWORD"));
        assertNotNull(System.getenv("GENESIS_TEST_POSTGRES_USER"));
        assertNotNull(System.getenv("GENESIS_TEST_POSTGRES_PASSWORD"));
        assertEquals("genesis_pr323_validation", connection.getCatalog());
        schema = "genesis_issue283_jpa_" + UUID.randomUUID().toString().replace("-", "");
        createFixture();

        Path project = temporaryDirectory.resolve("JpaProbe");
        Map<String, Object> metadata = createGeneratedService(project);
        assertTrue(String.valueOf(((List<Map<String, Object>>) metadata.get("dashboardQueries"))
                .getFirst().get("parametersJava")).contains("10"),
                "Metadata must generate an Integer bind literal for id > 10");
        Map<String, String> sqlByVisualization = new HashMap<>();
        for (Map<String, Object> query : (List<Map<String, Object>>) metadata.get("dashboardQueries")) {
            sqlByVisualization.put(String.valueOf(query.get("id")), String.valueOf(query.get("sql")));
        }
        assertTrue(sqlByVisualization.get("localTime").contains(
                "CAST(?1 AS TIME WITHOUT TIME ZONE)"), sqlByVisualization.get("localTime"));
        assertTrue(sqlByVisualization.get("offsetTime").contains(
                "CAST(?1 AS TIME WITH TIME ZONE)"), sqlByVisualization.get("offsetTime"));
        assertTrue(sqlByVisualization.get("countHaving").contains("WHERE (\"vente\".\"id\" > ?1)")
                        && sqlByVisualization.get("countHaving").contains("HAVING (COUNT(\"vente\".\"label\") > ?2)"),
                sqlByVisualization.get("countHaving"));
        writeJpaProject(project);

        Path mavenLog = temporaryDirectory.resolve("maven-test.log");
        Process process = new ProcessBuilder("mvn", "-o", "-B", "-Dstyle.color=never",
                "-f", project.resolve("pom.xml").toString(), "test")
                .directory(project.toFile())
                .redirectErrorStream(true)
                .redirectOutput(mavenLog.toFile())
                .start();
        boolean finished = process.waitFor(Duration.ofMinutes(3).toSeconds(), TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            fail("Temporary Spring Boot JPA test timed out after 3 minutes");
        }
        String output = Files.readString(mavenLog, StandardCharsets.UTF_8);
        assertTrue(output.contains("Started DashboardJpaBindingTest"),
                "Generated service test must start Spring Boot 3.3.6:\n" + output);
        assertTrue(output.contains("Hibernate ORM core version " + HIBERNATE_VERSION),
                "Unexpected Hibernate version in generated application:\n" + output);
        assertTrue(output.contains("binding parameter (1:INTEGER) <- [10]"),
                "Hibernate must bind the id threshold as INTEGER:\n" + output);
        for (String binding : List.of(
                "(1:BIGINT) <- [3000000000]",
                "(1:NUMERIC) <- [0.123456789012345678901234567890]",
                "(1:BOOLEAN) <- [true]",
                "(1:DATE) <- [2026-03-04]",
                "(1:VARCHAR) <- [10:00:00.987654]",
                "(1:TIMESTAMP) <- [2026-03-04T10:00:00.987654]",
                "(1:VARCHAR) <- [10:00:00.987654+03:00]",
                "(1:TIMESTAMP_UTC) <- [2026-03-04T10:00:00.987654+03:00]",
                "(1:UUID) <- [00000000-0000-0000-0000-000000000042]",
                "(1:VARCHAR) <- [001]",
                "(2:INTEGER) <- [2]",
                "(3:INTEGER) <- [42]",
                "(4:INTEGER) <- [10]",
                "(5:INTEGER) <- [42]",
                "(2:BIGINT) <- [0]",
                "(1:NUMERIC) <- [17.5]",
                "(1:VARCHAR) <- [10:00:00.987654]",
                "(1:VARCHAR) <- [10:00:00.987655]",
                "(1:VARCHAR) <- [10:00:00.987654+02:00]",
                "(1:VARCHAR) <- [10:00:00.987654+03:00]",
                "(2:VARCHAR) <- [10:00:00.987655+03:00]",
                "(1:VARCHAR) <- [10:00:00.987653]",
                "(2:VARCHAR) <- [10:00:00.987655]",
                "(2:VARCHAR) <- [10:00:00.987655+03:00]")) {
            assertTrue(output.contains("binding parameter " + binding),
                    "Hibernate did not report expected binding " + binding + ":\n" + output);
        }
        assertTrue(output.contains("Tests run: 1, Failures: 0, Errors: 0"),
                "Generated JPA test did not report one successful assertion:\n" + output);
        assertEquals(0, process.exitValue(), output);
    }

    @AfterEach
    void dropTemporarySchema() throws Exception {
        if (connection != null) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
            } finally {
                connection.commit();
                connection.close();
            }
        }
    }

    private void createFixture() throws Exception {
        connection.setAutoCommit(false);
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE SCHEMA \"" + schema + "\"");
            statement.execute("CREATE TABLE \"" + schema + "\".vente ("
                    + "id integer PRIMARY KEY, long_value bigint, amount numeric(38,30), active boolean, "
                    + "sale_date date, sale_time time(6), created_at timestamp(6), "
                    + "sale_time_tz timetz, created_at_tz timestamptz, token uuid, label text, "
                    + "sale_time_order time(6), sale_time_tz_order timetz)");
            statement.execute("INSERT INTO \"" + schema + "\".vente VALUES "
                    + "(2, 2000000000, 0.100000000000000000000000000000, true, "
                    + "DATE '2026-03-04', TIME '10:00:00.987654', TIMESTAMP '2026-03-04 10:00:00.987654', "
                    + "TIMETZ '10:00:00.987654+03:00', TIMESTAMPTZ '2026-03-04 10:00:00.987654+03:00', "
                    + "'00000000-0000-0000-0000-000000000002', '002', "
                    + "TIME '10:00:00.987653', TIMETZ '10:00:00.987653+03:00'), "
                    + "(10, 3000000000, 0.200000000000000000000000000000, false, "
                    + "DATE '2026-03-04', TIME '10:00:00.987654', TIMESTAMP '2026-03-04 10:00:00.987654', "
                    + "TIMETZ '10:00:00.987654+03:00', TIMESTAMPTZ '2026-03-04 10:00:00.987654+03:00', "
                    + "'00000000-0000-0000-0000-000000000010', '010', "
                    + "TIME '10:00:00.987654', TIMETZ '10:00:00.987654+03:00'), "
                    + "(42, 9000000000, 0.123456789012345678901234567890, true, "
                    + "DATE '2026-03-04', TIME '10:00:00.987654', TIMESTAMP '2026-03-04 10:00:00.987654', "
                    + "TIMETZ '10:00:00.987654+03:00', TIMESTAMPTZ '2026-03-04 10:00:00.987654+03:00', "
                    + "'00000000-0000-0000-0000-000000000042', '001', "
                    + "TIME '10:00:00.987655', TIMETZ '10:00:00.987655+03:00'), "
                    + "(84, 1000000000, 0.400000000000000000000000000000, false, "
                    + "DATE '2026-03-05', TIME '10:00:00.987654', TIMESTAMP '2026-03-05 10:00:00.987654', "
                    + "TIMETZ '10:00:00.987654+03:00', TIMESTAMPTZ '2026-03-05 10:00:00.987654+03:00', "
                    + "'00000000-0000-0000-0000-000000000084', '084', "
                    + "TIME '10:00:00.987653', TIMETZ '10:00:00.987653+03:00'), "
                    + "(85, 1000000000, 0.500000000000000000000000000000, false, "
                    + "DATE '2026-03-06', TIME '10:00:00.987654', TIMESTAMP '2026-03-06 10:00:00.987654', "
                    + "TIMETZ '10:00:00.987654+03:00', TIMESTAMPTZ '2026-03-06 10:00:00.987654+03:00', "
                    + "'00000000-0000-0000-0000-000000000085', '085', "
                    + "TIME '10:00:00.987655', TIMETZ '10:00:00.987655+03:00')");
        }
        connection.commit();
        verifyStoredTimesAndJdbcBinding();
    }

    private void verifyStoredTimesAndJdbcBinding() throws Exception {
        String table = "\"" + schema + "\".vente";
        assertEquals(List.of(2, 10, 42, 84, 85), queryIds(
                "SELECT id FROM " + table + " WHERE sale_time = TIME '10:00:00.987654' ORDER BY id"));
        assertEquals(List.of(2, 10, 42, 84, 85), queryIds(
                "SELECT id FROM " + table + " WHERE sale_time_tz = TIMETZ '10:00:00.987654+03:00' ORDER BY id"));

        try (Statement statement = connection.createStatement();
             var rows = statement.executeQuery(
                     "SELECT sale_time::text, EXTRACT(MICROSECONDS FROM sale_time)::bigint, "
                             + "sale_time_tz::text, EXTRACT(MICROSECONDS FROM sale_time_tz)::bigint "
                             + "FROM " + table + " WHERE id = 42")) {
            assertTrue(rows.next());
            assertEquals("10:00:00.987654", rows.getString(1));
            assertEquals(987654L, rows.getLong(2));
            assertTrue(rows.getString(3).contains("10:00:00.987654"));
            assertEquals(987654L, rows.getLong(4));
        }

        assertEquals(List.of(2, 10, 42, 84, 85), queryIds(
                "SELECT id FROM " + table + " WHERE sale_time = ? ORDER BY id",
                java.time.LocalTime.parse("10:00:00.987654")));
        assertEquals(List.of(2, 10, 42, 84, 85), queryIds(
                "SELECT id FROM " + table + " WHERE sale_time_tz = ? ORDER BY id",
                java.time.OffsetTime.parse("10:00:00.987654+03:00")));
        assertEquals(List.of(2, 10, 42, 84, 85), queryIds(
                "SELECT id FROM " + table
                        + " WHERE sale_time = CAST(? AS TIME WITHOUT TIME ZONE) ORDER BY id",
                "10:00:00.987654"));
        assertEquals(List.of(2, 10, 42, 84, 85), queryIds(
                "SELECT id FROM " + table
                        + " WHERE sale_time_tz = CAST(? AS TIME WITH TIME ZONE) ORDER BY id",
                "10:00:00.987654+03:00"));
        assertEquals(List.of(), queryIds(
                "SELECT id FROM " + table + " WHERE sale_time_tz = TIMETZ '10:00:00.987654+02:00' ORDER BY id"));
    }

    private List<Integer> queryIds(String sql) throws Exception {
        try (Statement statement = connection.createStatement();
             var rows = statement.executeQuery(sql)) {
            List<Integer> ids = new ArrayList<>();
            while (rows.next()) {
                ids.add(rows.getInt(1));
            }
            return ids;
        }
    }

    private List<Integer> queryIds(String sql, Object parameter) throws Exception {
        try (var statement = connection.prepareStatement(sql)) {
            statement.setObject(1, parameter);
            try (var rows = statement.executeQuery()) {
                List<Integer> ids = new ArrayList<>();
                while (rows.next()) {
                    ids.add(rows.getInt(1));
                }
                return ids;
            }
        }
    }

    private Map<String, Object> createGeneratedService(Path project) throws Exception {
        List<DashboardVisualizationGenerationModel> visualizations = List.of(
                visualization("integerAndCollections", integerAndCollectionsPlan()),
                visualization("longValue", singleFilterPlan("vente.long_value", ">", 3_000_000_000L)),
                visualization("exactDecimal", singleFilterPlan("vente.amount", "=",
                        new BigDecimal("0.123456789012345678901234567890"))),
                visualization("booleanValue", singleFilterPlan("vente.active", "=", true)),
                visualization("localDate", singleFilterPlan("vente.sale_date", "=",
                        java.time.LocalDate.parse("2026-03-04"))),
                visualization("localTime", singleFilterPlan("vente.sale_time", "=",
                        java.time.LocalTime.parse("10:00:00.987654"))),
                visualization("localDateTime", singleFilterPlan("vente.created_at", "=",
                        java.time.LocalDateTime.parse("2026-03-04T10:00:00.987654"))),
                visualization("offsetTime", singleFilterPlan("vente.sale_time_tz", "=",
                        java.time.OffsetTime.parse("10:00:00.987654+03:00"))),
                visualization("offsetDateTime", singleFilterPlan("vente.created_at_tz", "=",
                        java.time.OffsetDateTime.parse("2026-03-04T10:00:00.987654+03:00"))),
                visualization("uuidValue", singleFilterPlan("vente.token", "=",
                        UUID.fromString("00000000-0000-0000-0000-000000000042"))),
                visualization("text001", singleFilterPlan("vente.label", "=", "001")),
                visualization("localTimeOneMicrosecondApart",
                        singleFilterPlan("vente.sale_time", "=", java.time.LocalTime.parse("10:00:00.987655"))),
                visualization("offsetTimeOneMicrosecondApart",
                        singleFilterPlan("vente.sale_time_tz", "=", java.time.OffsetTime.parse("10:00:00.987655+03:00"))),
                visualization("offsetTimeDifferentOffset",
                        singleFilterPlan("vente.sale_time_tz", "=", java.time.OffsetTime.parse("10:00:00.987654+02:00"))),
                visualization("localTimeGt", singleFilterPlan("vente.sale_time_order", ">",
                        java.time.LocalTime.parse("10:00:00.987654"))),
                visualization("localTimeGte", singleFilterPlan("vente.sale_time_order", ">=",
                        java.time.LocalTime.parse("10:00:00.987654"))),
                visualization("localTimeLt", singleFilterPlan("vente.sale_time_order", "<",
                        java.time.LocalTime.parse("10:00:00.987654"))),
                visualization("localTimeLte", singleFilterPlan("vente.sale_time_order", "<=",
                        java.time.LocalTime.parse("10:00:00.987654"))),
                visualization("offsetTimeGt", singleFilterPlan("vente.sale_time_tz_order", ">",
                        java.time.OffsetTime.parse("10:00:00.987654+03:00"))),
                visualization("offsetTimeGte", singleFilterPlan("vente.sale_time_tz_order", ">=",
                        java.time.OffsetTime.parse("10:00:00.987654+03:00"))),
                visualization("offsetTimeLt", singleFilterPlan("vente.sale_time_tz_order", "<",
                        java.time.OffsetTime.parse("10:00:00.987654+03:00"))),
                visualization("offsetTimeLte", singleFilterPlan("vente.sale_time_tz_order", "<=",
                        java.time.OffsetTime.parse("10:00:00.987654+03:00"))),
                visualization("localTimeIn", singleFilterPlan("vente.sale_time_order", "in",
                        List.of(java.time.LocalTime.parse("10:00:00.987653"),
                                java.time.LocalTime.parse("10:00:00.987655")))),
                visualization("offsetTimeIn", singleFilterPlan("vente.sale_time_tz_order", "in",
                        List.of(java.time.OffsetTime.parse("10:00:00.987653+03:00"),
                                java.time.OffsetTime.parse("10:00:00.987655+03:00")))),
                visualization("localTimeBetween", singleFilterPlan("vente.sale_time_order", "between",
                        List.of(java.time.LocalTime.parse("10:00:00.987654"),
                                java.time.LocalTime.parse("10:00:00.987655")))),
                visualization("offsetTimeBetween", singleFilterPlan("vente.sale_time_tz_order", "between",
                        List.of(java.time.OffsetTime.parse("10:00:00.987654+03:00"),
                                java.time.OffsetTime.parse("10:00:00.987655+03:00")))),
                visualization("countHaving", countHavingPlan()),
                visualization("averageHaving", averageHavingPlan()));
        DashboardPageGenerationModel page = new DashboardPageGenerationModel();
            page.setId("jpa");
            page.setTitle("JPA binding");
            page.setVisualizations(new ArrayList<>(visualizations));
            DashboardGenerationModel generation = new DashboardGenerationModel();
            generation.setPages(List.of(page));

            Map<String, Object> metadata = SpringMvcDashboardMetadataProvider.getDashboardHashMap(generation);
            HashMap<String, Object> templateData = new HashMap<>(metadata);
            templateData.put("destinationFolder", project.getParent().toString());
            templateData.put("projectName", project.getFileName().toString());
            templateData.put("groupLink", "test");
            templateData.put("groupLinkPath", "test");
            templateData.put("databaseType", "PostgreSQL");

            FrameworkMVC framework = Stream.of(FileUtils.fromYaml(
                            FrameworkMVC[].class, Constantes.FRAMEWORK_MVC_YAML))
                    .flatMap(Stream::of)
                    .filter(item -> item.getId() == Constantes.Spring_MVC_ID)
                    .findFirst()
                    .orElseThrow();
            FilesEdit serviceTemplate = framework.getDashboardFiles().stream()
                    .filter(file -> "DashboardService".equals(file.getFileType()))
                    .findFirst()
                    .orElseThrow();
            FilesEdit controllerTemplate = framework.getDashboardFiles().stream()
                    .filter(file -> "DashboardController".equals(file.getFileType()))
                    .findFirst()
                    .orElseThrow();
            ProjectGenerator.renderFilesEdits(List.of(serviceTemplate, controllerTemplate), templateData);
        return metadata;
    }

    private DashboardQueryPlan integerAndCollectionsPlan() {
        DashboardQueryPlan plan = basePlan();
        plan.getSelections().add(selection("id", "vente.id"));
        DashboardSelectionAliases.assign(plan);
        plan.getOptions().getFilters().add(filter("vente.id", ">", 10));
        plan.getOptions().getFilters().add(filter("vente.id", "in", List.of(2, 42)));
        plan.getOptions().getFilters().add(filter("vente.id", "between", List.of(10, 42)));
        return plan;
    }

    private DashboardQueryPlan singleFilterPlan(String column, String operator, Object value) {
        DashboardQueryPlan plan = basePlan();
        plan.getSelections().add(selection("id", "vente.id"));
        DashboardSelectionAliases.assign(plan);
        plan.getOptions().getFilters().add(filter(column, operator, value));
        return plan;
    }

    private DashboardQueryPlan countHavingPlan() {
        DashboardQueryPlan plan = basePlan();
        DashboardQuerySelection count = selection("count_label", "vente.label");
        count.setStatisticExpression(new DashboardStatisticExpression(
                StatisticType.COUNT, "vente.label", "count_label", false));
        plan.getSelections().add(count);
        DashboardSelectionAliases.assign(plan);
        DashboardFilterGroup filters = new DashboardFilterGroup();
        filters.setOperator(DashboardLogicalOperator.AND);
        filters.addChild(filter("vente.id", ">", 10));
        DashboardFilter having = filter("vente.label", ">", 0L);
        having.setSelectionAlias(count.getAlias());
        filters.addChild(having);
        plan.getOptions().getFilters().add(filters);
        return plan;
    }

    private DashboardQueryPlan averageHavingPlan() {
        DashboardQueryPlan plan = basePlan();
        DashboardQuerySelection average = selection("average_id", "vente.id");
        average.setStatisticExpression(new DashboardStatisticExpression(
                StatisticType.AVG, "vente.id", "average_id", false));
        plan.getSelections().add(average);
        DashboardSelectionAliases.assign(plan);
        DashboardFilter having = filter("vente.id", ">", new BigDecimal("17.5"));
        having.setSelectionAlias(average.getAlias());
        plan.getOptions().getFilters().add(having);
        return plan;
    }

    private DashboardQueryPlan basePlan() {
        DashboardQueryPlan plan = new DashboardQueryPlan();
        plan.setDatabaseId(Constantes.PostgreSQL_ID);
        plan.setSource(new DashboardDataSource("vente", DashboardSourceType.TABLE));
        return plan;
    }

    private static DashboardVisualizationGenerationModel visualization(String id, DashboardQueryPlan plan) {
        DashboardVisualizationGenerationModel visualization = new DashboardVisualizationGenerationModel();
        visualization.setId(id);
        visualization.setTitle(id);
        visualization.setType(DashboardVisualizationType.TABLE);
        visualization.setQueryPlan(plan);
        return visualization;
    }

    private static DashboardQuerySelection selection(String key, String column) {
        DashboardQuerySelection selection = new DashboardQuerySelection();
        selection.setKey(key);
        selection.setColumnName(column);
        selection.setRole(DashboardFieldRole.COLUMN);
        return selection;
    }

    private static DashboardFilter filter(String column, String operator, Object value) {
        return new DashboardFilter(column, operator, value, DashboardLogicalOperator.AND);
    }

    private void writeJpaProject(Path project) throws IOException {
        Files.createDirectories(project.resolve("src/main/java/test/jpaprobe"));
        Files.createDirectories(project.resolve("src/test/java/test/jpaprobe"));
        Files.createDirectories(project.resolve("src/test/resources"));
        Path generatedService;
        Path generatedController;
        try (Stream<Path> paths = Files.walk(project.getParent())) {
            List<Path> generatedFiles = paths.filter(Files::isRegularFile).toList();
            generatedService = generatedFiles.stream()
                    .filter(path -> path.getFileName().toString().equals("DashboardService.java"))
                    .findFirst().orElseThrow();
            generatedController = generatedFiles.stream()
                    .filter(path -> path.getFileName().toString().equals("DashboardController.java"))
                    .findFirst().orElseThrow();
        }
        Path serviceTarget = project.resolve("src/main/java/test/jpaprobe/services/DashboardService.java");
        Files.createDirectories(serviceTarget.getParent());
        Files.copy(generatedService, serviceTarget);
        Path controllerTarget = project.resolve("src/main/java/test/jpaprobe/controllers/DashboardController.java");
        Files.createDirectories(controllerTarget.getParent());
        Files.copy(generatedController, controllerTarget);

        Files.writeString(project.resolve("pom.xml"), """
                <project xmlns="http://maven.apache.org/POM/4.0.0"
                         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
                  <modelVersion>4.0.0</modelVersion>
                  <parent>
                    <groupId>org.springframework.boot</groupId>
                    <artifactId>spring-boot-starter-parent</artifactId>
                    <version>%s</version>
                    <relativePath/>
                  </parent>
                  <groupId>test</groupId>
                  <artifactId>jpa-probe</artifactId>
                  <version>1.0-SNAPSHOT</version>
                  <properties><java.version>21</java.version></properties>
                  <dependencies>
                    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-data-jpa</artifactId></dependency>
                    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-web</artifactId></dependency>
                    <dependency><groupId>org.postgresql</groupId><artifactId>postgresql</artifactId><version>42.7.3</version></dependency>
                    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-test</artifactId><scope>test</scope></dependency>
                  </dependencies>
                </project>
                """.formatted(BOOT_VERSION));
        Files.writeString(project.resolve("src/test/resources/application.properties"), """
                spring.datasource.url=%s%s
                spring.datasource.username=%s
                spring.datasource.password=%s
                spring.jpa.hibernate.ddl-auto=none
                spring.jpa.open-in-view=false
                spring.jpa.show-sql=true
                logging.level.org.hibernate.SQL=DEBUG
                logging.level.org.hibernate.orm.jdbc.bind=TRACE
                """.formatted(
                System.getenv("GENESIS_TEST_POSTGRES_URL"),
                (System.getenv("GENESIS_TEST_POSTGRES_URL").contains("?") ? "&" : "?")
                        + "currentSchema=" + schema,
                System.getenv("GENESIS_TEST_POSTGRES_USER"),
                System.getenv("GENESIS_TEST_POSTGRES_PASSWORD")));
        Files.writeString(project.resolve("src/test/java/test/jpaprobe/JpaProbeApplication.java"), """
                package test.jpaprobe;
                @org.springframework.boot.SpringBootConfiguration
                @org.springframework.boot.autoconfigure.EnableAutoConfiguration
                @org.springframework.context.annotation.ComponentScan("test.jpaprobe")
                public class JpaProbeApplication { }
                """);
        Files.writeString(project.resolve("src/test/java/test/jpaprobe/DashboardJpaBindingTest.java"), """
                package test.jpaprobe;
                import test.jpaprobe.services.DashboardService;
                @org.springframework.boot.test.context.SpringBootTest(classes = JpaProbeApplication.class)
                class DashboardJpaBindingTest {
                    @org.springframework.beans.factory.annotation.Autowired
                    test.jpaprobe.services.DashboardService dashboardService;

                    @jakarta.persistence.PersistenceContext
                    jakarta.persistence.EntityManager entityManager;

                    @org.junit.jupiter.api.Test
                    void executesGeneratedTypedQueriesWithHibernate() {
                        assertIds(entityManager.createNativeQuery(
                                "SELECT id FROM \\"vente\\" WHERE sale_time = ?")
                                        .setParameter(1, java.time.LocalTime.parse("10:00:00.987654"))
                                        .getResultList(),
                                java.util.List.of());
                        assertIds(entityManager.createNativeQuery(
                                "SELECT id FROM \\"vente\\" WHERE sale_time_tz = ?")
                                        .setParameter(1, java.time.OffsetTime.parse("10:00:00.987654+03:00"))
                                        .getResultList(),
                                java.util.List.of());
                        assertIds(entityManager.createNativeQuery(
                                "SELECT id FROM \\"vente\\" WHERE sale_time = CAST(? AS TIME WITHOUT TIME ZONE)")
                                        .setParameter(1, "10:00:00.987654")
                                        .getResultList(),
                                java.util.List.of(2, 10, 42, 84, 85));
                        assertIds(entityManager.createNativeQuery(
                                "SELECT id FROM \\"vente\\" WHERE sale_time_tz = CAST(? AS TIME WITH TIME ZONE)")
                                        .setParameter(1, "10:00:00.987654+03:00")
                                        .getResultList(),
                                java.util.List.of(2, 10, 42, 84, 85));
                        var data = dashboardService.loadDashboard();
                        org.junit.jupiter.api.Assertions.assertAll(
                                () -> assertIds(data, "integerAndCollections", java.util.List.of(42)),
                                () -> assertIds(data, "longValue", java.util.List.of(42)),
                                () -> assertIds(data, "exactDecimal", java.util.List.of(42)),
                                () -> assertIds(data, "booleanValue", java.util.List.of(2, 42)),
                                () -> assertIds(data, "localDate", java.util.List.of(2, 10, 42)),
                                () -> assertIds(data, "localTime", java.util.List.of(2, 10, 42, 84, 85)),
                                () -> assertIds(data, "localDateTime", java.util.List.of(2, 10, 42)),
                                () -> assertIds(data, "offsetTime", java.util.List.of(2, 10, 42, 84, 85)),
                                () -> assertIds(data, "offsetDateTime", java.util.List.of(2, 10, 42)),
                                () -> assertIds(data, "uuidValue", java.util.List.of(42)),
                                () -> assertIds(data, "text001", java.util.List.of(42)),
                                () -> assertIds(data, "localTimeOneMicrosecondApart", java.util.List.of()),
                                () -> assertIds(data, "offsetTimeOneMicrosecondApart", java.util.List.of()),
                                () -> assertIds(data, "offsetTimeDifferentOffset", java.util.List.of()),
                                () -> assertIds(data, "localTimeGt", java.util.List.of(42, 85)),
                                () -> assertIds(data, "localTimeGte", java.util.List.of(10, 42, 85)),
                                () -> assertIds(data, "localTimeLt", java.util.List.of(2, 84)),
                                () -> assertIds(data, "localTimeLte", java.util.List.of(2, 10, 84)),
                                () -> assertIds(data, "offsetTimeGt", java.util.List.of(42, 85)),
                                () -> assertIds(data, "offsetTimeGte", java.util.List.of(10, 42, 85)),
                                () -> assertIds(data, "offsetTimeLt", java.util.List.of(2, 84)),
                                () -> assertIds(data, "offsetTimeLte", java.util.List.of(2, 10, 84)),
                                () -> assertIds(data, "localTimeIn", java.util.List.of(2, 42, 84, 85)),
                                () -> assertIds(data, "offsetTimeIn", java.util.List.of(2, 42, 84, 85)),
                                () -> assertIds(data, "localTimeBetween", java.util.List.of(10, 42, 85)),
                                () -> assertIds(data, "offsetTimeBetween", java.util.List.of(10, 42, 85)),
                                () -> org.junit.jupiter.api.Assertions.assertEquals(
                                        DashboardService.DashboardStatus.SUCCESS,
                                        data.get("countHaving").status(), data.toString()),
                                () -> org.junit.jupiter.api.Assertions.assertEquals(3L,
                                        ((Number) data.get("countHaving").rows().getFirst().values().iterator().next()).longValue()),
                                () -> org.junit.jupiter.api.Assertions.assertEquals(
                                        DashboardService.DashboardStatus.SUCCESS,
                                        data.get("averageHaving").status(), data.toString()),
                                () -> org.junit.jupiter.api.Assertions.assertEquals(0,
                                        new java.math.BigDecimal(data.get("averageHaving").rows().getFirst()
                                                .values().iterator().next().toString())
                                                .compareTo(new java.math.BigDecimal("44.6"))));
                    }

                    private static void assertIds(
                            java.util.Map<String, DashboardService.DashboardResult> data,
                            String key,
                            java.util.List<Integer> expected) {
                        org.junit.jupiter.api.Assertions.assertEquals(
                                expected.isEmpty()
                                        ? DashboardService.DashboardStatus.EMPTY
                                        : DashboardService.DashboardStatus.SUCCESS,
                                data.get(key).status(), data.toString());
                        java.util.List<Integer> actual = data.get(key).rows().stream()
                                .map(row -> ((Number) row.values().iterator().next()).intValue())
                                .sorted()
                                .toList();
                        org.junit.jupiter.api.Assertions.assertEquals(expected, actual, data.toString());
                    }

                    private static void assertIds(java.util.List<?> values, java.util.List<Integer> expected) {
                        java.util.List<Integer> actual = values.stream()
                                .map(value -> ((Number) value).intValue())
                                .sorted()
                                .toList();
                        org.junit.jupiter.api.Assertions.assertEquals(expected, actual);
                    }
                }
                """);
    }
}
