package org.labs.genesis.wizards;

import org.junit.jupiter.api.Test;
import org.labs.genesis.config.ProjectGenerationContext;
import org.labs.genesis.config.langage.Framework;
import org.labs.genesis.config.langage.FrameworkMVC;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FrontendConfigurationWizardStepTest {

    @Test
    void frontendStepVisibilityFollowsFrameworkCapability() {
        ProjectGenerationContext context = new ProjectGenerationContext();

        context.setFramework(new FrameworkMVC());
        assertTrue(FrontendConfigurationWizardStep.isFrontendStepVisible(context));

        Framework webApi = new Framework();
        webApi.setUseFrontendApp(true);
        context.setFramework(webApi);
        assertTrue(FrontendConfigurationWizardStep.isFrontendStepVisible(context));

        Framework eureka = new Framework();
        eureka.setUseFrontendApp(false);
        context.setFramework(eureka);
        assertFalse(FrontendConfigurationWizardStep.isFrontendStepVisible(context));

        Framework gateway = new Framework();
        gateway.setUseFrontendApp(false);
        context.setFramework(gateway);
        assertFalse(FrontendConfigurationWizardStep.isFrontendStepVisible(context));

        Framework incompatible = new Framework();
        incompatible.setUseFrontendApp(false);
        context.setFramework(incompatible);
        assertFalse(FrontendConfigurationWizardStep.isFrontendStepVisible(context));
    }

    @Test
    void frontendStepIsHiddenOutsideCompleteProjectGeneration() {
        ProjectGenerationContext context = new ProjectGenerationContext();
        context.setFramework(new FrameworkMVC());

        context.getGenerationProcess().setSynchGenerationProcess(true);
        context.getGenerationProcess().setGenerateProjectProcess(false);

        assertFalse(FrontendConfigurationWizardStep.isFrontendStepVisible(context));
    }
}
