package dashboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.labs.genesis.config.Constantes;
import org.labs.genesis.config.ProjectGenerationContext;
import org.labs.genesis.config.langage.Framework;
import org.labs.genesis.config.langage.FrameworkMVC;
import org.labs.genesis.config.langage.ViewsTemplate;
import org.labs.genesis.config.langage.generator.indicator.IntellijGenerationProcess;
import org.labs.genesis.config.langage.generator.project.ProjectGenerator;
import org.labs.genesis.dashboard.generation.DashboardGenerationCapability;
import org.labs.genesis.dashboard.model.DashboardConfiguration;
import org.labs.genesis.dashboard.model.DashboardPage;
import org.labs.genesis.dashboard.model.DashboardVisualization;
import org.labs.utils.FileUtils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DashboardGenerationCapabilityTest {

    @Test
    void supportsSpringMvcWithoutRequiringAnEnabledDashboardConfiguration() throws Exception {
        TestContext context = compatibleSpringMvcContext();
        context.setDashboardConfiguration(null);

        assertTrue(DashboardGenerationCapability.supports(context));
        assertFalse(DashboardGenerationCapability.shouldGenerate(context));

        context.setDashboardConfiguration(enabledDashboard());
        assertTrue(DashboardGenerationCapability.shouldGenerate(context));
    }

    @Test
    void rejectsIgnoredDisabledOrInvalidSpringMvcViewConfiguration() throws Exception {
        TestContext context = compatibleSpringMvcContext();
        context.setDashboardConfiguration(enabledDashboard());

        context.setGenerateViewsTemplates(false);
        assertFalse(DashboardGenerationCapability.supports(context));
        assertFalse(DashboardGenerationCapability.shouldGenerate(context));

        context = compatibleSpringMvcContext();
        context.setDashboardConfiguration(enabledDashboard());
        context.getFrameworkMVC().getView().setDashboard(null);
        assertFalse(DashboardGenerationCapability.supports(context));

        context = compatibleSpringMvcContext();
        context.setDashboardConfiguration(enabledDashboard());
        context.getFrameworkMVC().getView().setLayout(null);
        assertFalse(DashboardGenerationCapability.supports(context));

        context = compatibleSpringMvcContext();
        context.setDashboardConfiguration(enabledDashboard());
        context.getFrameworkMVC().getView().setToGenerate(false);
        assertFalse(DashboardGenerationCapability.supports(context));
    }

    @Test
    void rejectsMissingDashboardOrLayoutTemplatesAndMissingDashboardFiles() throws Exception {
        TestContext context = compatibleSpringMvcContext();
        context.setDashboardConfiguration(enabledDashboard());
        context.getViewsTemplate().setDashboardTemplate("MissingDashboardTemplate");
        assertFalse(DashboardGenerationCapability.supports(context));

        context = compatibleSpringMvcContext();
        context.setDashboardConfiguration(enabledDashboard());
        context.getViewsTemplate().setLayoutTemplate("MissingLayoutTemplate");
        assertFalse(DashboardGenerationCapability.supports(context));

        context = compatibleSpringMvcContext();
        context.setDashboardConfiguration(enabledDashboard());
        context.getViewsTemplate().setDashboardTemplate(" ");
        assertFalse(DashboardGenerationCapability.supports(context));

        context = compatibleSpringMvcContext();
        context.setDashboardConfiguration(enabledDashboard());
        context.getFrameworkMVC().setDashboardFiles(List.of());
        assertFalse(DashboardGenerationCapability.supports(context));

        context = compatibleSpringMvcContext();
        context.setDashboardConfiguration(enabledDashboard());
        context.getFrameworkMVC().setDashboardFiles(context.getFrameworkMVC().getDashboardFiles().stream()
                .filter(file -> !"DashboardJavascript".equals(file.getFileType())).toList());
        assertFalse(DashboardGenerationCapability.supports(context));
    }

    @Test
    void requiresAnEnabledDashboardWithAtLeastOneVisualizationToGenerate() throws Exception {
        TestContext context = compatibleSpringMvcContext();
        DashboardConfiguration configuration = new DashboardConfiguration();
        context.setDashboardConfiguration(configuration);
        assertTrue(DashboardGenerationCapability.supports(context));
        assertFalse(DashboardGenerationCapability.shouldGenerate(context));

        configuration.setEnabled(false);
        configuration.getPages().add(pageWithVisualization());
        assertFalse(DashboardGenerationCapability.shouldGenerate(context));

        configuration.setEnabled(true);
        assertTrue(DashboardGenerationCapability.shouldGenerate(context));

        configuration.getPages().clear();
        configuration.getPages().add(new DashboardPage());
        assertFalse(DashboardGenerationCapability.shouldGenerate(context));
    }

    @Test
    void rejectsNonDashboardFrameworksAndGenerationModesEvenWithLegacyEnabledConfiguration() throws Exception {
        TestContext context = compatibleSpringMvcContext();
        context.setDashboardConfiguration(new ObjectMapper().readValue(
                writeLegacyDashboardConfiguration(), DashboardConfiguration.class));

        Framework restApi = ProjectGenerator.frameworks.get(Constantes.Spring_REST_API_ID);
        context.setFramework(restApi);
        assertFalse(DashboardGenerationCapability.supports(context));
        assertFalse(DashboardGenerationCapability.shouldGenerate(context));

        context = compatibleSpringMvcContext();
        context.setDashboardConfiguration(enabledDashboard());
        context.getGenerationProcess().setSynchGenerationProcess(true);
        assertFalse(DashboardGenerationCapability.supports(context));

        context = compatibleSpringMvcContext();
        context.setDashboardConfiguration(enabledDashboard());
        context.getGenerationProcess().setRunToCodeGenerationProcess(true);
        assertFalse(DashboardGenerationCapability.supports(context));

        context = compatibleSpringMvcContext();
        context.setDashboardConfiguration(enabledDashboard());
        context.getGenerationProcess().setGenerateProjectProcess(false);
        assertFalse(DashboardGenerationCapability.supports(context));

        context = compatibleSpringMvcContext();
        context.setDashboardConfiguration(enabledDashboard());
        context.setGenerateProjectStructure(false);
        assertFalse(DashboardGenerationCapability.supports(context));
    }

    @Test
    void rejectsOtherLoadedMvcFrameworksIncludingRazorAndDjango() throws IOException {
        FrameworkMVC[] frameworks = FileUtils.fromYaml(
                FrameworkMVC[].class, Constantes.FRAMEWORK_MVC_YAML);
        for (FrameworkMVC framework : frameworks) {
            framework.setViewsTemplate();
            ProjectGenerationContext context = new ProjectGenerationContext();
            context.setFramework(framework);
            context.setViewsTemplate(framework.getViewsTemplate().stream()
                    .filter(template -> template.getId() == 1)
                    .findFirst().orElse(null));
            context.setDashboardConfiguration(enabledDashboard());

            if (framework.getId() != Constantes.Spring_MVC_ID) {
                assertFalse(DashboardGenerationCapability.supports(context), framework.getName());
                assertFalse(DashboardGenerationCapability.shouldGenerate(context), framework.getName());
            }
        }
    }

    @Test
    void duplicateWithNoTablesPreservesWhetherMvcViewsAreEnabled() throws Exception {
        ProjectGenerationContext context = compatibleSpringMvcContext();
        context.setGenerateViewsTemplates(false);
        context.setRelationParameters(new ArrayList<>());
        context.setGenerationOptions(new ArrayList<>());
        context.setFrontendGenerationOptions(new ArrayList<>());

        ProjectGenerationContext duplicate = context.duplicateWithNoTables();

        assertFalse(duplicate.isGenerateViewsTemplates());
        assertFalse(DashboardGenerationCapability.supports(duplicate));
        duplicate.setGenerateViewsTemplates(true);
        assertTrue(DashboardGenerationCapability.supports(duplicate));
    }

    private static TestContext compatibleSpringMvcContext() throws IOException {
        FrameworkMVC framework = Arrays.stream(FileUtils.fromYaml(
                        FrameworkMVC[].class, Constantes.FRAMEWORK_MVC_YAML))
                .filter(candidate -> candidate.getId() == Constantes.Spring_MVC_ID)
                .findFirst().orElseThrow();
        framework.setViewsTemplate();
        ViewsTemplate template = framework.getViewsTemplate().stream()
                .filter(candidate -> candidate.getId() == 1)
                .findFirst().orElseThrow();

        TestContext context = new TestContext();
        context.setFramework(framework);
        context.setViewsTemplate(template);
        context.setGenerateViewsTemplates(true);
        context.setGenerateProjectStructure(true);
        context.setGenerationProcess(new IntellijGenerationProcess());
        return context;
    }

    private static DashboardConfiguration enabledDashboard() {
        DashboardConfiguration configuration = new DashboardConfiguration();
        configuration.setEnabled(true);
        configuration.getPages().add(pageWithVisualization());
        return configuration;
    }

    private static String writeLegacyDashboardConfiguration() {
        return """
                {
                  "enabled": true,
                  "pages": [{"id": "legacy", "visualizations": [{"id": "legacy-chart"}]}]
                }
                """;
    }

    private static DashboardPage pageWithVisualization() {
        DashboardPage page = new DashboardPage();
        page.setId("overview");
        page.setVisualizations(new ArrayList<>(List.of(new DashboardVisualization())));
        return page;
    }

    private static final class TestContext extends ProjectGenerationContext {
        FrameworkMVC getFrameworkMVC() {
            return (FrameworkMVC) getFramework();
        }
    }
}
