package org.labs.genesis.config.langage.generator.project;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.labs.genesis.config.Constantes;
import org.labs.genesis.config.langage.FilesEdit;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SpringEnvImportTest {

    @TempDir
    Path destinationFolder;

    @ParameterizedTest
    @ValueSource(ints = {
            Constantes.Spring_REST_API_ID,
            Constantes.Spring_Eureka_Server_ID,
            Constantes.Spring_Api_Gateway_ID,
            Constantes.Spring_MVC_ID
    })
    @DisplayName("application.yml lit le .env du backend depuis le backend et depuis son dossier parent")
    void importsBackendEnvFromBackendAndParentFolder(int frameworkId) throws Exception {
        List<FilesEdit> applicationYml = ProjectGenerator.findFrameworkById(frameworkId).getAdditionalFiles().stream()
                .filter(file -> "ApplicationYml".equals(file.getFileType()))
                .toList();
        HashMap<String, Object> metadata = ProjectMetadataProvider.getInitialHashMap(
                destinationFolder.toString(), "lib", "org.test");

        ProjectGenerator.renderFilesEdits(applicationYml, metadata);

        JsonNode imports = new YAMLMapper()
                .readTree(destinationFolder.resolve("Lib/src/main/resources/application.yml").toFile())
                .at("/spring/config/import");
        assertEquals(
                List.of("optional:file:.env[.properties]", "optional:file:Lib/.env[.properties]"),
                StreamSupport.stream(imports.spliterator(), false).map(JsonNode::asText).toList());
    }
}
