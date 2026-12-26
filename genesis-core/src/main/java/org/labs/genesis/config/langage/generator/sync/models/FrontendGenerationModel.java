package org.labs.genesis.config.langage.generator.sync.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.labs.genesis.config.ProjectGenerationContext;
import org.labs.genesis.config.langage.FrameworkMVC;
import org.labs.genesis.config.langage.ViewsTemplate;
import org.labs.genesis.config.langage.generator.project.ProjectGenerator;
import org.labs.genesis.frontend.FrontendLanguage;
import org.labs.genesis.frontend.generator.FrontendFramework;

import java.io.IOException;

@Getter
@Setter
@NoArgsConstructor
public class FrontendGenerationModel {
    private Boolean useFrontend;
    private int port;
    private int frameworkId;
    private int languageId;
    private int viewsId;

    public FrontendGenerationModel(ProjectGenerationContext context) {
        this.useFrontend = isFrontendRequested(context);
        this.port = resolvePort(context);
        if (context.getFrontendFramework() != null) {
            this.frameworkId = context.getFrontendFramework().getId();
        }
        else {
            this.frameworkId = 0;
        }
        if (context.getFrontendLanguage() != null) {
            this.languageId = context.getFrontendLanguage().getId();
        }
        else {
            this.languageId = 0;
        }
        if (context.getViewsTemplate() != null) {
            this.viewsId = context.getViewsTemplate().getId();
        }
        else {
            this.viewsId = 0;
        }
    }

    private static boolean isFrontendRequested(ProjectGenerationContext context) {
        return context.isGenerateFrontendApp() && context.getFrontendFramework() != null;
    }

    /**
     * @return le port du frontend, ou 0 s'il est inutilisable et qu'aucun frontend n'est demandé
     * @throws IllegalArgumentException si un frontend est demandé avec un port inutilisable
     */
    public static int resolvePort(ProjectGenerationContext context) {
        String port = context.getFrontendPort();
        try {
            int value = Integer.parseInt(port);
            if (value >= 1 && value <= 65535) {
                return value;
            }
        } catch (NumberFormatException ignored) {
            // Même traitement qu'un port hors limites.
        }
        if (isFrontendRequested(context)) {
            throw new IllegalArgumentException("Port du frontend invalide : « " + port + " ». Choisir un nombre entre 1 et 65535.");
        }
        return 0;
    }

    @JsonIgnore
    public String getPortString() {
        return port > 0 ? String.valueOf(port) : null;
    }

    public void addToContext(ProjectGenerationContext context) throws IOException {
        FrontendLanguage language = ProjectGenerator.findFrontendLanguageById(getLanguageId());
        FrontendFramework framework = ProjectGenerator.findFrontendFrameworkById(getFrameworkId());
        ViewsTemplate viewsTemplate = null;
        if (getViewsId() > 0 && context.getFramework() instanceof FrameworkMVC mvc){
            mvc.setViewsTemplate();
            viewsTemplate = mvc.findViewsTemplateById(getViewsId());
        }
        context.setFrontendLanguage(language);
        context.setFrontendFramework(framework);
        context.setGenerateFrontendApp(getUseFrontend());
        context.setFrontendPort(getPortString());
        context.setViewsTemplate(viewsTemplate);
    }
}