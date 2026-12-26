package org.labs.genesis.config.langage.generator.project;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.labs.genesis.config.Constantes;
import org.labs.genesis.config.ProjectGenerationContext;
import org.labs.genesis.config.langage.generator.indicator.NoOpProgressReporter;
import org.labs.genesis.config.langage.generator.indicator.ProgressReporter;
import org.labs.genesis.config.tools.DockerConfiguration;
import org.labs.genesis.config.tools.GitConfiguration;
import org.labs.genesis.connexion.Credentials;
import org.labs.genesis.connexion.model.TableMetadata;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CancellationException;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Une génération qui échoue ou qui est annulée laisse la destination dans son état initial. */
class AtomicGenerationTest {
    private static final String SCRIPT = """
            CREATE TABLE author (id INTEGER PRIMARY KEY, name TEXT NOT NULL);
            CREATE TABLE book (
                id INTEGER PRIMARY KEY,
                title TEXT NOT NULL,
                author_id INTEGER,
                CONSTRAINT fk_book_author FOREIGN KEY (author_id) REFERENCES author(id)
            );
            """;

    @TempDir
    Path location;

    @BeforeEach
    void addUserFile() throws IOException {
        Files.writeString(location.resolve("notes.txt"), "fichier de l'utilisateur");
    }

    @Test
    void createsTheWholeProject() throws Exception {
        new ProjectGenerator().generateProject(context("Library"));

        assertThat(snapshot(location).keySet())
                .contains("notes.txt", "Library/genesis-context.json", "Library/Library/pom.xml",
                        "Library/Library/src/main/java/org/demo/library/models/Book.java")
                .noneMatch(path -> path.startsWith(GenerationTransaction.STAGING_PREFIX));
    }

    @Test
    void leavesNothingWhenGenerationFailsHalfway() throws Exception {
        Map<String, String> before = snapshot(location);

        assertThatThrownBy(() -> failingAfterComponents("Library").generateProject(context("Library")))
                .hasMessageContaining("panne provoquée");

        assertThat(snapshot(location)).isEqualTo(before);
    }

    @Test
    void leavesNothingWhenGitFails() throws Exception {
        Map<String, String> before = snapshot(location);
        ProjectGenerator generator = new ProjectGenerator() {
            @Override
            protected void initLocalGit(ProjectGenerationContext context) throws Exception {
                throw new IOException("git indisponible");
            }
        };

        assertThatThrownBy(() -> generator.generateProject(context("Library"))).hasMessage("git indisponible");

        assertThat(snapshot(location)).isEqualTo(before);
    }

    @Test
    void leavesNothingWhenCanceled() throws Exception {
        Map<String, String> before = snapshot(location);
        ProgressReporter canceledAtSecondTable = new NoOpProgressReporter() {
            private boolean canceled;

            @Override
            public void setText2(String text) {
                canceled |= text.endsWith("book");
            }

            @Override
            public boolean isCanceled() {
                return canceled;
            }
        };

        assertThatThrownBy(() -> new ProjectGenerator().generateProject(context("Library"), canceledAtSecondTable))
                .isInstanceOf(CancellationException.class);

        assertThat(snapshot(location)).isEqualTo(before);
    }

    @Test
    void removesTheLocationItCreatedWhenGenerationFails() {
        ProjectGenerationContext context = context("Library");
        context.setDestinationFolder(location.resolve("new/projects").toString());

        assertThatThrownBy(() -> failingAfterComponents("Library").generateProject(context));

        assertThat(location.resolve("new")).doesNotExist();
    }

    @Test
    void refusesAnExistingFolderWithoutTouchingIt() throws Exception {
        Files.createDirectories(location.resolve("Library/Library"));
        Files.writeString(location.resolve("Library/Library/pom.xml"), "modifié à la main");
        Map<String, String> before = snapshot(location);

        assertThatThrownBy(() -> new ProjectGenerator().generateProject(context("Library")))
                .isInstanceOf(IOException.class)
                .hasMessageContaining(location.resolve("Library").toString())
                .hasMessageContaining("existe déjà");

        assertThat(snapshot(location)).isEqualTo(before);
    }

    @Test
    void acceptsAnEmptyExistingFolder() throws Exception {
        Files.createDirectory(location.resolve("Library"));

        new ProjectGenerator().generateProject(context("Library"));

        assertThat(location.resolve("Library/genesis-context.json")).exists();
    }

    @Test
    void createsNoProjectWhenOneOfThemFails() throws Exception {
        Map<String, String> before = snapshot(location);
        List<ProjectGenerationContext> contexts = List.of(context("First"), context("Second"));

        assertThatThrownBy(() -> failingAfterComponents("Second").generateProjects(contexts, new NoOpProgressReporter()))
                .hasMessageContaining("panne provoquée");

        assertThat(snapshot(location)).isEqualTo(before);
    }

    @Test
    void refusesTwoProjectsWithTheSameDestination() throws Exception {
        Map<String, String> before = snapshot(location);
        List<ProjectGenerationContext> contexts = List.of(context("Library"), context("Library"));

        assertThatThrownBy(() -> new ProjectGenerator().generateProjects(contexts, new NoOpProgressReporter()))
                .hasMessageContaining("Library");

        assertThat(snapshot(location)).isEqualTo(before);
    }

    @Test
    void secondAttemptGivesTheSameProjectAsAFirstSuccess(@TempDir Path other) throws Exception {
        ProjectGenerationContext retried = context("Library");
        assertThatThrownBy(() -> failingAfterComponents("Library").generateProject(retried));
        new ProjectGenerator().generateProject(retried);

        ProjectGenerationContext direct = context("Library");
        direct.setDestinationFolder(other.toString());
        new ProjectGenerator().generateProject(direct);

        assertThat(retried.getDestinationParentFolder()).isEqualTo(location.toString());
        assertThat(snapshot(location.resolve("Library"))).isEqualTo(snapshot(other.resolve("Library")));
    }

    @Test
    void keepsTheProjectAndWarnsWhenGitHubFails() throws Exception {
        ProjectGenerator generator = new ProjectGenerator() {
            @Override
            protected void pushToGitHub(ProjectGenerationContext context) throws Exception {
                throw new IOException("jeton refusé");
            }
        };

        List<String> warnings = generator.generateProjects(List.of(context("Library")), new NoOpProgressReporter());

        assertThat(warnings).singleElement().asString().contains("Library", "GitHub", "jeton refusé");
        assertThat(location.resolve("Library/genesis-context.json")).exists();
    }

    private static ProjectGenerator failingAfterComponents(String projectName) {
        return new ProjectGenerator() {
            @Override
            public void generateFullProjectStrucutres(ProjectGenerationContext context, List<TableMetadata> entities,
                                                      ProgressReporter indicator) throws Exception {
                if (projectName.equals(context.getProjectName())) {
                    throw new IllegalStateException("panne provoquée");
                }
                super.generateFullProjectStrucutres(context, entities, indicator);
            }
        };
    }

    private ProjectGenerationContext context(String projectName) {
        Credentials credentials = new Credentials()
                .setHost("localhost").setPort("5432").setSchemaName("public").setDatabaseName("demo").setUser("demo").setPwd("");
        ProjectGenerationContext context = new ProjectGenerationContext();
        context.setProjectName(projectName).setDestinationFolder(location.toString()).setGroupLink("org.demo");
        context.setDatabase(ProjectGenerator.databases.get(Constantes.PostgreSQL_ID));
        context.getDatabase().setCredentials(credentials);
        context.setCredentials(credentials);
        context.setLanguage(ProjectGenerator.languages.get(Constantes.Java_ID));
        context.setFramework(ProjectGenerator.frameworks.get(Constantes.Spring_REST_API_ID));
        context.setProject(ProjectGenerator.projects.get(Constantes.Maven_ID));
        context.setProjectPort("8080");
        context.setProjectDescription("Demo");
        context.setLanguageConfiguration(new HashMap<>(Map.of("languageVersion", "21", "frameworkVersion", "3.4.1")));
        context.setFrameworkConfiguration(new HashMap<>(Map.of("loggingLevel", "INFO", "hibernateDdlAuto", "none",
                "securityType", "", "cacheProvider", "NONE")));
        context.setGenerationOptions(List.of("Model", "DAO", "Service", "Controller"));
        context.setGenerateFrontendApp(false);
        context.setFrontendPort("5173");
        context.setRelationParameters(new ArrayList<>());
        context.setGitConfiguration(new GitConfiguration());
        context.setDockerConfiguration(new DockerConfiguration());
        context.setSqlScript(SCRIPT);
        context.setTables();
        return context;
    }

    private static Map<String, String> snapshot(Path root) throws IOException {
        Map<String, String> files = new TreeMap<>();
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path path : paths.toList()) {
                String relative = root.relativize(path).toString().replace('\\', '/');
                files.put(relative, Files.isDirectory(path) ? "<dossier>" : Files.readString(path));
            }
        }
        return files;
    }
}
