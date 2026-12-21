package org.labs.genesis.utils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.labs.genesis.config.ProjectGenerationContext;
import org.labs.utils.StringUtils;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class GenesisProjectOpenerTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void opensTheGeneratedSnakeCaseProjectRootInsteadOfAPascalCaseSibling() throws Exception {
        ProjectGenerationContext context = new ProjectGenerationContext()
                .setDestinationFolder(temporaryDirectory.toString())
                .setProjectName("test_issue");
        context.setGenerateFrontendApp(false);
        Path projectRoot = temporaryDirectory.resolve(StringUtils.majStart("test_issue"));
        Files.createDirectories(projectRoot);

        assertEquals(projectRoot, GenesisProjectOpener.resolveTargetFolder(context));
        assertFalse(Files.exists(temporaryDirectory.resolve(StringUtils.toPascalCase("test_issue"))));
    }

    @Test
    void opensTheParentContainerWhenASeparateFrontendProjectWasGenerated() throws Exception {
        ProjectGenerationContext context = new ProjectGenerationContext()
                .setDestinationFolder(temporaryDirectory.toString())
                .setProjectName("test_issue");
        context.setWebappFolder("webapp");
        context.setGenerateFrontendApp(true);
        Files.createDirectories(Path.of(context.getProjectRootFolder()));
        Files.createDirectories(temporaryDirectory.resolve("Test_issueWebapp"));

        assertEquals(temporaryDirectory, GenesisProjectOpener.resolveTargetFolder(context));
    }
}
