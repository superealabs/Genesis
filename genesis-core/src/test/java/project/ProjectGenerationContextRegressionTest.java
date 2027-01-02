package project;

import org.junit.jupiter.api.Test;
import org.labs.genesis.config.ProjectGenerationContext;
import org.labs.genesis.connexion.model.RelationParameter;
import org.labs.genesis.connexion.model.TableMetadata;

import java.util.Dictionary;
import java.util.List;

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
