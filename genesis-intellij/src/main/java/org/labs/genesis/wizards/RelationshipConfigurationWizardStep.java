package org.labs.genesis.wizards;

import com.intellij.ide.util.projectWizard.ModuleWizardStep;
import com.intellij.openapi.options.ConfigurationException;
import lombok.Setter;
import org.labs.genesis.config.ProjectGenerationContext;
import org.labs.genesis.connexion.model.RelationParameter;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.context.GenerationContextManager;
import org.labs.genesis.forms.RelationshipConfigurationForm;

import javax.swing.*;
import java.util.ArrayList;
import java.util.Dictionary;
import java.util.List;
import java.util.Objects;

public class RelationshipConfigurationWizardStep extends ModuleWizardStep {
    private final RelationshipConfigurationForm relationshipConfigurationForm;
    @Setter
    private GenerationContextManager generationContextManager;
    private List<RelationParameter> detectedRelations = List.of();

    public RelationshipConfigurationWizardStep(GenerationContextManager generationContextManager){
        this.generationContextManager = generationContextManager;
        this.relationshipConfigurationForm = new RelationshipConfigurationForm();
    }

    @Override
    public JComponent getComponent() {
        return this.relationshipConfigurationForm.getMainPanel();
    }

    @Override
    public void updateDataModel() {
        try {
            List<RelationParameter> relations = new ArrayList<>(relationshipConfigurationForm.getRelationParameters());
            generationContextManager.getContext().setRelationParameters(relations);
        }
        catch (Exception e){
            throw new RuntimeException(e);
        }
    }

    public void updateTableSelects(Dictionary<String,List<TableMetadata>> relations) {
        this.relationshipConfigurationForm.populateSelect(relations);
        if (generationContextManager != null && generationContextManager.getContext() != null) {
            ProjectGenerationContext context = generationContextManager.getContext();
            // Le contexte peut contenir les relations d'une ancienne sélection : la détection repart de zéro.
            context.setRelationParameters(null);
            List<RelationParameter> autoRelations = context.autoDetectRelationParameters();
            this.relationshipConfigurationForm.setTableData(applyUserChoices(autoRelations));
            this.detectedRelations = autoRelations;
        }
    }

    /** Reprend les relations modifiées par l'utilisateur et écarte celles qu'il a supprimées. */
    private List<RelationParameter> applyUserChoices(List<RelationParameter> autoRelations) {
        List<RelationParameter> choices = relationshipConfigurationForm.getRelationParameters();
        return autoRelations.stream()
                .filter(relation -> choices.contains(relation) || !detectedRelations.contains(relation))
                .map(relation -> choices.contains(relation) ? choices.get(choices.indexOf(relation)) : relation)
                .toList();
    }

    public void updateTableSelects() {
        updateTableSelects(generationContextManager.getContext());
    }

    public void updateTableSelects(ProjectGenerationContext context) {
        this.relationshipConfigurationForm.populateSelect(context.splitTableByRelations());
        List<RelationParameter> autoRelations = context.autoDetectRelationParameters();
        this.relationshipConfigurationForm.setTableData(autoRelations);
    }

    @Override
    public boolean isStepVisible() {
        return this.generationContextManager.getContext().getGenerationProcess().isGenerateProjectProcess() ||
               this.generationContextManager.getContext().getGenerationProcess().isSynchGenerationProcess();
    }
}
