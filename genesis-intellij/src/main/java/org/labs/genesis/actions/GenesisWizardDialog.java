package org.labs.genesis.actions;

import com.intellij.ide.util.projectWizard.ModuleWizardStep;
import com.intellij.ide.wizard.AbstractWizard;
import com.intellij.openapi.options.ConfigurationException;
import com.intellij.openapi.progress.ProcessCanceledException;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import org.jetbrains.annotations.Nullable;
import org.labs.genesis.config.ProjectGenerationContext;
import org.labs.genesis.context.GenerationContextManager;
import org.labs.genesis.wizards.*;
import org.labs.genesis.wizards.router.GenesisWizardRouter;
import org.labs.genesis.wizards.router.WizardMode;

import java.util.ArrayList;
import java.util.List;

public class GenesisWizardDialog extends AbstractWizard<ModuleWizardStep> {
    private final List<ModuleWizardStep> stepsList = new ArrayList<>();

    public GenesisWizardDialog(@Nullable Project project) {
        super("Genesis Project Generator", project);

        ProjectGenerationContext context = new ProjectGenerationContext();
        List<ProjectGenerationContext> listContexts = new ArrayList<>();
        GenerationContextManager manager = new GenerationContextManager(context);

        DataSourceChoiceWizardStep dataSourceChoiceWizardStep = new DataSourceChoiceWizardStep(manager);
        GitConfigurationWizardStep gitConfigurationWizardStep = new GitConfigurationWizardStep(manager);
        DockerConfigurationWizardStep dockerConfigurationWizardStep = new DockerConfigurationWizardStep(manager);
        SpecificConfigurationWizardStep specificConfigurationWizardStep = new SpecificConfigurationWizardStep(manager, listContexts);
        DatabaseConfigurationWizardStep databaseConfigurationWizardStep = new DatabaseConfigurationWizardStep(manager, listContexts, dataSourceChoiceWizardStep);
        ScriptDatabaseConfigurationWizardStep scriptDatabaseConfigurationWizardStep = new ScriptDatabaseConfigurationWizardStep(manager, dataSourceChoiceWizardStep);
        RelationshipConfigurationWizardStep relationshipConfigurationWizardStep = new RelationshipConfigurationWizardStep(manager);
        GenerationOptionWizardStep generationOptionWizardStep = new GenerationOptionWizardStep(manager, listContexts, specificConfigurationWizardStep, relationshipConfigurationWizardStep);

        FirstWizardStep firstWizardStep = new FirstWizardStep(manager);
        RuleToCodeWizardStep ruleToCodeWizardStep = new RuleToCodeWizardStep(manager);
        RuleToCodeWizardAIStep ruleToCodeWizardAIStep = new RuleToCodeWizardAIStep(manager);

        SynchGenerationWizardStep syncGenerationWizardStep = new SynchGenerationWizardStep(manager);
        SyncProjectLoaderWizardStep syncProjectLoaderWizardStep = new SyncProjectLoaderWizardStep(manager, relationshipConfigurationWizardStep, syncGenerationWizardStep);

        FrontendConfigurationWizardStep frontendConfigurationWizardStep = new FrontendConfigurationWizardStep(manager, listContexts);
        InitializationWizardStep initializationWizardStep = new InitializationWizardStep(manager, listContexts, specificConfigurationWizardStep, frontendConfigurationWizardStep);

        stepsList.add(firstWizardStep);
        stepsList.add(dataSourceChoiceWizardStep);
        stepsList.add(ruleToCodeWizardStep);
        stepsList.add(ruleToCodeWizardAIStep);
        stepsList.add(syncProjectLoaderWizardStep);
        stepsList.add(initializationWizardStep);
        stepsList.add(databaseConfigurationWizardStep);
        stepsList.add(scriptDatabaseConfigurationWizardStep);
        stepsList.add(generationOptionWizardStep);
        stepsList.add(relationshipConfigurationWizardStep);
        stepsList.add(frontendConfigurationWizardStep);
        stepsList.add(gitConfigurationWizardStep);
        stepsList.add(dockerConfigurationWizardStep);
        stepsList.add(specificConfigurationWizardStep);
        stepsList.add(syncGenerationWizardStep);

        for (ModuleWizardStep step : stepsList) {
            addStep(step);
        }

        init();
    }

    @Override
    protected int getNextStep(int step) {
        FirstWizardStep firstStep = (FirstWizardStep) stepsList.getFirst();
        WizardMode mode = GenesisWizardRouter.getMode(firstStep.getFirstForm());
        return GenesisWizardRouter.getNextStepIndex(step, mode, stepsList);
    }

    @Override
    protected int getPreviousStep(int step) {
        FirstWizardStep firstStep = (FirstWizardStep) stepsList.getFirst();
        WizardMode mode = GenesisWizardRouter.getMode(firstStep.getFirstForm());
        return GenesisWizardRouter.getPreviousStepIndex(step, mode, stepsList);
    }

    @Override
    protected void doNextAction() {
        ModuleWizardStep currentStep = stepsList.get(getCurrentStep());
        try {
            if (!currentStep.validate()) return;
            currentStep.updateDataModel();
        } catch (ConfigurationException e) {
            Messages.showErrorDialog(getContentPane(), e.getLocalizedMessage(), "Validation Error");
            return;
        }
        super.doNextAction();
    }

    @Override
    protected void doOKAction() {
        ModuleWizardStep currentStep = stepsList.get(getCurrentStep());
        try {
            if (!currentStep.validate()) return;
            currentStep.updateDataModel();
        } catch (ConfigurationException e) {
            Messages.showErrorDialog(getContentPane(), e.getLocalizedMessage(), "Validation Error");
            return;
        } catch (ProcessCanceledException e) {
            // Génération annulée ou en échec, déjà signalée : garder l'assistant ouvert pour réessayer.
            return;
        }
        super.doOKAction();
    }
}
