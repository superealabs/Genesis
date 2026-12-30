package org.labs.genesis.config.langage.generator.project;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.labs.genesis.config.Constantes;
import org.labs.genesis.config.ProjectGenerationContext;
import org.labs.genesis.config.langage.generator.sync.SyncGenerator;
import org.labs.genesis.config.langage.generator.sync.models.FrontendGenerationModel;
import org.labs.genesis.connexion.Credentials;
import org.labs.genesis.frontend.generator.frameworkFrontend.FrameworkFrontendMetadataProvider;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static utils.TestUtils.createBaseContext;

/** Le frontend, Git et Docker sont facultatifs : leur absence ne bloque pas la génération. */
class OptionalConfigurationGenerationTest {
    private static final int REACT_ID = 3;

    @TempDir
    Path location;

    @Test
    void generatesABackendWithoutFrontendGitOrDocker() throws Exception {
        ProjectGenerationContext context = backendContext();

        new ProjectGenerator().generateProject(context);

        Path project = location.resolve("Library");
        assertThat(project.resolve("Library/pom.xml")).exists();
        assertThat(project.resolve("genesis-context.json")).exists();
        assertThat(project.resolve(".git")).doesNotExist();
        assertThat(project.resolve("docker-compose.yml")).doesNotExist();
    }

    @Test
    void reloadsABackendWithoutFrontend() throws Exception {
        new ProjectGenerator().generateProject(backendContext());

        ProjectGenerationContext reloaded = new SyncGenerator().loadProjectContext(location.resolve("Library").toString());

        assertThat(reloaded.isGenerateFrontendApp()).isFalse();
        assertThat(reloaded.getFrontendFramework()).isNull();
        assertThat(reloaded.getFrontendPort()).isNull();
    }

    @Test
    void usesTheFrameworkPortInTheGeneratedFrontend() throws Exception {
        ProjectGenerationContext context = withFrontend(backendContext());

        new ProjectGenerator().generateProject(context);

        Path frontend = Path.of(FrameworkFrontendMetadataProvider.getWebappFolder(context));
        assertThat(Files.readString(frontend.resolve("vite.config.ts"))).contains("port: 3000,");
        assertThat(Files.readString(frontend.resolve(".env"))).contains("VITE_APP_PORT=3000");
        assertThat(Files.readString(location.resolve("Library/Library/.env"))).contains("CORS_ALLOWED_ORIGINS=http://localhost:3000");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "abc", "0", "70000"})
    void ignoresAMissingOrInvalidPortWithoutFrontend(String port) {
        ProjectGenerationContext context = backendContext();
        context.setFrontendPort(port);

        FrontendGenerationModel model = new FrontendGenerationModel(context);

        assertThat(model.getUseFrontend()).isFalse();
        assertThat(model.getPort()).isZero();
    }

    @Test
    void keepsAValidPortWithoutFrontend() {
        ProjectGenerationContext context = backendContext();
        context.setFrontendPort("5173");

        assertThat(new FrontendGenerationModel(context).getPort()).isEqualTo(5173);
    }

    @ParameterizedTest
    @CsvSource(value = {"null, 3000", "'', 3000", "' ', 3000", "4321, 4321"}, nullValues = "null")
    void usesTheChosenPortOrTheFrameworkPortWithFrontend(String port, int expected) {
        ProjectGenerationContext context = withFrontend(backendContext());
        context.setFrontendPort(port);

        FrontendGenerationModel model = new FrontendGenerationModel(context);

        assertThat(model.getUseFrontend()).isTrue();
        assertThat(model.getPort()).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "0", "-1", "70000"})
    void refusesAnInvalidPortWithFrontendBeforeWritingAnything(String port) {
        ProjectGenerationContext context = withFrontend(backendContext());
        context.setFrontendPort(port);

        assertThatThrownBy(() -> new ProjectGenerator().generateProject(context))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(port);
        assertThat(location).isEmptyDirectory();
    }

    /** Comme la CLI : aucun framework frontend choisi, et {@code generateFrontendApp} garde sa valeur par défaut. */
    private ProjectGenerationContext backendContext() {
        ProjectGenerationContext context = createBaseContext("Library", "org.demo", "8080", location.toString(), "Demo");
        Credentials credentials = new Credentials()
                .setHost("localhost").setPort("3306").setDatabaseName("demo").setUser("demo").setPwd("");
        context.setDatabase(ProjectGenerator.databases.get(Constantes.MySQL_ID));
        context.getDatabase().setCredentials(credentials);
        context.setCredentials(credentials);
        context.setLanguage(ProjectGenerator.languages.get(Constantes.Java_ID));
        context.setFramework(ProjectGenerator.frameworks.get(Constantes.Spring_REST_API_ID));
        context.setProject(ProjectGenerator.projects.get(Constantes.Maven_ID));
        context.setLanguageConfiguration(new HashMap<>(Map.of("languageVersion", "21", "frameworkVersion", "3.4.1")));
        context.setFrameworkConfiguration(new HashMap<>(Map.of("loggingLevel", "INFO", "hibernateDdlAuto", "none",
                "securityType", "", "cacheProvider", "NONE")));
        context.setGenerationOptions(List.of("Model", "DAO", "Service", "Controller"));
        context.setRelationParameters(new ArrayList<>());
        context.setSqlScript("CREATE TABLE author (id INTEGER PRIMARY KEY, name TEXT NOT NULL);");
        context.setTables();
        return context;
    }

    private static ProjectGenerationContext withFrontend(ProjectGenerationContext context) {
        context.setFrontendFramework(ProjectGenerator.frontendFrameworks.get(REACT_ID));
        context.setFrontendLanguage(ProjectGenerator.frontendLanguage.get(1));
        return context;
    }
}
