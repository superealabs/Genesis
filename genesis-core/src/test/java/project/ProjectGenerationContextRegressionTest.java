package project;

import org.junit.jupiter.api.Test;
import org.labs.genesis.config.ProjectGenerationContext;
import org.labs.genesis.connexion.model.RelationParameter;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.config.langage.generator.sync.SyncGenerator;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Dictionary;
import java.util.List;

import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.junit.jupiter.api.Assertions.*;

class ProjectGenerationContextRegressionTest {

    @Test
    void splitTableByRelationsHandlesMissingMetadata() {
        ProjectGenerationContext context = new ProjectGenerationContext();

        Dictionary<String, List<TableMetadata>> result = context.splitTableByRelations();

        assertNotNull(result.get("PARENTS"));
        assertTrue(result.get("PARENTS").isEmpty());
        assertNotNull(result.get("CHILDS"));
        assertTrue(result.get("CHILDS").isEmpty());
    }

    @Test
    void resolvesHistoricalSpringMvcProjectRoot() throws Exception {
        Path temp = Files.createTempDirectory("genesis-sync-historical-");
        Path historicalRoot = temp.resolve("Project");
        Files.createDirectories(historicalRoot.resolve("src/main/java"));

        ProjectGenerationContext context = new ProjectGenerationContext();
        context.setProjectName("Project");
        context.resolveSyncProjectRoot(temp);

        assertEquals(historicalRoot.normalize().toString(), context.getProjectRootFolder());
    }

    @Test
    void resolvesNewProjectRootWithoutAddingMajStartFolder() throws Exception {
        Path temp = Files.createTempDirectory("genesis-sync-new-");
        Files.createDirectories(temp.resolve("src/main/java"));

        ProjectGenerationContext context = new ProjectGenerationContext();
        context.setProjectName("test_issue");
        context.resolveSyncProjectRoot(temp);

        assertEquals(temp.normalize().toString(), context.getProjectRootFolder());
    }

    @Test
    void rejectsAmbiguousProjectSourceTree() throws Exception {
        Path temp = Files.createTempDirectory("genesis-sync-ambiguous-");
        Files.createDirectories(temp.resolve("src/main/java"));
        Files.createDirectories(temp.resolve("TestIssue/src/main/java"));

        ProjectGenerationContext context = new ProjectGenerationContext();
        context.setProjectName("test_issue");

        assertThrows(IllegalStateException.class,
                () -> context.resolveSyncProjectRoot(temp));
    }

    @Test
    void loadsTemporaryHistoricalProjectThroughSyncGenerator() throws Exception {
        Path temp = Files.createTempDirectory("genesis-old-sync-");
        Path sourceContext = Path.of("/home/vanille/Documents/stage/SpringMVC/Project/genesis-context.json");
        assumeTrue(Files.isRegularFile(sourceContext),
                "The prepared historical Spring MVC project is not available");
        Files.copy(sourceContext, temp.resolve("genesis-context.json"));
        Files.createDirectories(temp.resolve("Project/src/main/java"));

        ProjectGenerationContext context = new SyncGenerator().loadProjectContext(temp.toString());

        assertEquals(temp.resolve("Project").normalize().toString(),
                context.getProjectRootFolder());
        assertEquals(temp.getParent().normalize().toString(),
                context.getDestinationParentFolder());
    }

    @Test
    void reconcileRelationParametersHandlesMissingMetadata() {
        ProjectGenerationContext context = new ProjectGenerationContext();
        context.setEntityTables(List.of());

        assertTrue(context.reconcileRelationParameters().isEmpty());
    }

    @Test
    void databaseChangeInvalidatesOnlyDatabaseDependentMetadata() {
        ProjectGenerationContext context = new ProjectGenerationContext();
        RelationParameter relation = new RelationParameter("client", "vente", true, true);
        context.setEntityNames(List.of("client", "vente"));
        context.setViewNames(List.of("report"));
        context.setEntityTables(List.of(new TableMetadata()));
        context.setViewTables(List.of(new TableMetadata()));
        context.setRelationParameters(List.of(relation));

        context.invalidateTableMetadataAfterDatabaseChange();

        assertTrue(context.getEntityNames().isEmpty());
        assertTrue(context.getViewNames().isEmpty());
        assertTrue(context.getEntityTables().isEmpty());
        assertTrue(context.getViewTables().isEmpty());
        assertTrue(context.getRelationParameters().isEmpty());
    }
}
