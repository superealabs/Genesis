package org.labs.genesis.dashboard.generation;

import org.labs.genesis.config.Constantes;
import org.labs.genesis.config.ProjectGenerationContext;
import org.labs.genesis.config.langage.FrameworkMVC;
import org.labs.utils.FileUtils;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public final class DashboardGenerationCapability {

    private DashboardGenerationCapability() {
    }

    public static boolean supports(ProjectGenerationContext context) {

        if (context == null
                || context.getGenerationProcess() == null
                || !context.getGenerationProcess().isGenerateProjectProcess()
                || context.getGenerationProcess().isSynchGenerationProcess()
                || context.getGenerationProcess().isRunToCodeGenerationProcess()
                || !context.isGenerateProjectStructure()
                || !context.isGenerateViewsTemplates()) {
            return false;
        }

        if (!(context.getFramework() instanceof FrameworkMVC framework)) {
            return false;
        }

        if (!Objects.equals(framework.getId(), Constantes.Spring_MVC_ID)) {
            return false;
        }

        if (!Boolean.TRUE.equals(framework.getUseDB())) {
            return false;
        }

        var view = framework.getView();

        if (view == null
                || !Boolean.TRUE.equals(view.getToGenerate())
                || !"Thymeleaf".equalsIgnoreCase(view.getViewTemplateEngine())
                || view.getDashboard() == null
                || view.getLayout() == null) {
            return false;
        }

        var template = context.getViewsTemplate();

        if (template == null
                || !hasText(template.getTemplate())
                || !hasText(template.getLayoutTemplate())
                || !hasText(template.getDashboardTemplate())) {
            return false;
        }

        return templateExists(template.getTemplate(), template.getLayoutTemplate()) && templateExists(template.getTemplate(), template.getDashboardTemplate()) && hasDashboardFiles(framework);
    }

    public static boolean shouldGenerate(ProjectGenerationContext context) {

        if (!supports(context)) {
            return false;
        }

        var configuration = context.getDashboardConfiguration();

        return configuration != null
                && configuration.isEnabled()
                && configuration.getPages() != null
                && configuration.getPages().stream()
                .filter(Objects::nonNull)
                .anyMatch(page ->
                        page.getVisualizations() != null && !page.getVisualizations().isEmpty()
                );
    }

    private static boolean templateExists(String directory, String template) {

        String path = Constantes.TEMPLATES_PATH
                + "/" + directory
                + "/" + template
                + "." + Constantes.TEMPLATE_EXT;

        return FileUtils.class.getClassLoader().getResource(path) != null;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static boolean hasDashboardFiles(FrameworkMVC framework) {

        if (framework.getDashboardFiles() == null) {
            return false;
        }

        Set<String> requiredTypes = Set.of(
                "DashboardService",
                "DashboardController",
                "DashboardJavascript"
        );

        Set<String> availableTypes = framework.getDashboardFiles()
                .stream()
                .filter(Objects::nonNull)
                .filter(file -> hasText(file.getContent()))
                .filter(file -> hasText(file.getDestinationPath()))
                .filter(file -> hasText(file.getFileName()))
                .filter(file -> hasText(file.getExtension()))
                .map(file -> file.getFileType())
                .collect(Collectors.toSet());

        return availableTypes.containsAll(requiredTypes);
    }
}