package frontend;

import org.junit.jupiter.api.Test;
import org.labs.genesis.config.Constantes;
import org.labs.genesis.config.langage.generator.project.ProjectGenerator;
import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.engine.GenesisTemplateEngine;
import org.labs.genesis.frontend.generator.frameworkFrontend.FrameworkFrontendMetadataProvider;

import static org.assertj.core.api.Assertions.assertThat;

class ReactViewServiceTest {

    @Test
    void importsEveryApiFunctionUsedByTheServiceOfAView() throws Exception {
        ColumnMetadata id = new ColumnMetadata();
        id.setName("id");
        id.setType("Long");
        id.setFrontEndType("number");
        id.setUiType("number");
        id.setColumnType("int8");
        id.setPrimary(true);
        id.setReferencedColumn("");
        TableMetadata view = new TableMetadata();
        view.setTableName("v_stock");
        view.setClassName("VStock");
        view.setIsView(true);
        view.setColumns(new ColumnMetadata[]{id});
        view.setPrimaryColumn(id);

        var service = ProjectGenerator.findFrontendFrameworkById(Constantes.REACT_ID).getServiceComponent();
        var metadata = FrameworkFrontendMetadataProvider.getHashMapIntermediaire(view, "/destination", "testProject");
        String rendered = new GenesisTemplateEngine().render(service.getImports() + service.getMethods(), metadata);

        assertThat(rendered)
                .contains("return create<VStock>", "return update<VStock>", "remove('/")
                .contains("import { getById, search, create, remove, update } from \"@/services/api\"");
    }
}
