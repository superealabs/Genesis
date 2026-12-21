package org.labs.genesis.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.labs.genesis.config.langage.FilesEdit;
import org.labs.genesis.config.langage.generator.project.ProjectGenerator;
import org.labs.genesis.config.langage.generator.project.ProjectMetadataProvider;
import org.labs.utils.StringUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProjectGenerationContextDestinationTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void generationPathsUseTheTemplateMajStartConvention() throws Exception {
        for (String projectName : List.of(
                "test_issue",
                "TestIssue",
                "testIssue",
                "gestion_des_ventes",
                "test")) {
            Path parent = temporaryDirectory.resolve(projectName);
            ProjectGenerationContext context = new ProjectGenerationContext()
                    .setDestinationFolder(parent.toString())
                    .setProjectName(projectName);
            Path projectRoot = parent.resolve(StringUtils.majStart(projectName));

            assertEquals(parent.toString(), context.getDestinationParentFolder());
            assertEquals(projectRoot.toString(), context.getDestinationFolder());
            assertEquals(projectRoot.toString(), context.getProjectRootFolder());

            FilesEdit marker = new FilesEdit();
            marker.setFileType("Test");
            marker.setFileName("generated");
            marker.setExtension("txt");
            marker.setContent("generated");
            marker.setDestinationPath("${destinationFolder}/${majStart(projectName)}/src");
            ProjectGenerator.renderFilesEdits(
                    List.of(marker),
                    ProjectMetadataProvider.getInitialHashMap(parent.toString(), projectName, "test"));

            assertEquals("generated", Files.readString(projectRoot.resolve("src/generated.txt")));
            Path pascalCaseAlternative = parent.resolve(StringUtils.toPascalCase(projectName));
            if (!pascalCaseAlternative.equals(projectRoot)) {
                assertFalse(Files.exists(pascalCaseAlternative),
                        "A second project directory must not be created for " + projectName);
            }
        }
    }
}
