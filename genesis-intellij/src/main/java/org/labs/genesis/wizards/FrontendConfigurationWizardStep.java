package org.labs.genesis.wizards;

import com.intellij.ide.util.projectWizard.ModuleWizardStep;
import com.intellij.openapi.options.ConfigurationException;
import com.intellij.openapi.ui.Messages;
import org.labs.genesis.config.Constantes;
import org.labs.genesis.config.ProjectGenerationContext;
import org.labs.genesis.config.langage.Framework;
import org.labs.genesis.config.langage.FrameworkMVC;
import org.labs.genesis.config.langage.generator.project.ProjectGenerator;
import org.labs.genesis.context.GenerationContextManager;
import org.labs.genesis.forms.FrontendConfigurationForm;
import org.labs.genesis.frontend.FrontendLanguage;
import org.labs.genesis.frontend.generator.FrontendFramework;
import org.labs.genesis.frontend.generator.model.FrontendLayout;
import org.labs.genesis.frontend.generator.model.InterfaceLang;
import org.labs.genesis.frontend.generator.model.ProjectBranding;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;

public class FrontendConfigurationWizardStep extends ModuleWizardStep {
    private final FrontendConfigurationForm frontendConfigurationForm;
    private final List<ProjectGenerationContext> listProjectGenerationContexts;
    private final GenerationContextManager generationContextManager;
    private final FrontendLayout frontendLayout;
    private final ProjectBranding branding;
    private boolean frontendGenerationChoiceMade;

    public FrontendConfigurationWizardStep(GenerationContextManager generationContextManager,List<ProjectGenerationContext> listProjectGenerationContexts){
        this.frontendConfigurationForm = new FrontendConfigurationForm(listProjectGenerationContexts);
        this.generationContextManager = generationContextManager;
        this.listProjectGenerationContexts = listProjectGenerationContexts ;
        this.frontendLayout = new FrontendLayout();
        this.branding = new ProjectBranding();
        frontendConfigurationForm.getFrontendGeneration().addActionListener(e -> frontendGenerationChoiceMade = true);
        frontendConfigurationForm.getContextList().addActionListener(e -> frontendGenerationChoiceMade = false);
        listenerAddFrontendFramework();
    }
    private boolean checkFrontendConfigurationInMultiProject() {
        if (getTargetContext().getFramework() instanceof FrameworkMVC) {
            return true;
        }
        return frontendConfigurationForm.getFrontendGeneration().isSelected()
                || frontendConfigurationForm.getFrontendFrameworkOptions().getSelectedItem() != null;
    }
    private void listenerAddFrontendFramework() {
        frontendConfigurationForm.getAddFrontendButton().addActionListener(e -> updateDataModelMulti());
    }
    @Override
    public void updateStep() {
        SwingUtilities.invokeLater(() -> {
            boolean isMultiProject = !listProjectGenerationContexts.isEmpty();
            frontendConfigurationForm.refreshUI(isMultiProject);
        });
    }
    @Override
    public JComponent getComponent() {
        return this.frontendConfigurationForm.getMainPanel();
    }

    @Override
    public void updateDataModel() {
        if (!checkFrontendConfigurationInMultiProject()) {
            Messages.showErrorDialog(
                    frontendConfigurationForm.getMainPanel(),
                    "One or more projects don't have a framework frontend.",
                    "Error"
            );
            throw new IllegalArgumentException("Error, one or more projects don't have a framework frontend.");
        }
        ProjectGenerationContext context = getTargetContext();
        synchronizeFrontendGeneration(context);
        if (context.getFramework() instanceof FrameworkMVC) {
            context.setGenerateFrontendApp(true);
            context.setGenerateViewsTemplates(true);
            initializeMvcViewsTemplate(context);
            frontendGenerationChoiceMade = false;
            return;
        }
        if (frontendConfigurationForm.getFrontendGeneration().isSelected()) {
            frontendGenerationChoiceMade = false;
            return;
        }
        context.setFrontendLanguage((FrontendLanguage)frontendConfigurationForm.getFrontendLanguageOptions().getSelectedItem());
        context.setFrontendFramework((FrontendFramework) frontendConfigurationForm.getFrontendFrameworkOptions().getSelectedItem());
        context.setFrontendPort(frontendConfigurationForm.getPortInput().getText().trim());
        updateLayout();
        updateBranding();
        context.getFrontendFramework().setFrontendLayout(this.frontendLayout);
        context.getFrontendFramework().setProjectBranding(this.branding);
        if (context.getFramework() instanceof FrameworkMVC) {
            ((FrameworkMVC) context.getFramework()).setFrontendLayout(this.frontendLayout);
            ((FrameworkMVC) context.getFramework()).setProjectBranding(this.branding);

            if (context.getFramework().getId() == Constantes.Django_ID) {
                context.setViewsTemplate(((FrameworkMVC) context.getFramework()).findViewsTemplateById(2));
            } else {
                context.setViewsTemplate(((FrameworkMVC) context.getFramework()).findViewsTemplateById(1));
            }
        }
        frontendGenerationChoiceMade = false;
    }
    public void updateDataModelMulti(){
        try {
            if (multivalidate()) {
                ProjectGenerationContext newProjectGenerationContext = getTargetContext();
                synchronizeFrontendGeneration(newProjectGenerationContext, true);
                if (newProjectGenerationContext.getFramework() instanceof FrameworkMVC) {
                    newProjectGenerationContext.setGenerateFrontendApp(true);
                    newProjectGenerationContext.setGenerateViewsTemplates(true);
                    initializeMvcViewsTemplate(newProjectGenerationContext);
                    frontendGenerationChoiceMade = false;
                    Messages.showInfoMessage(
                            frontendConfigurationForm.getMainPanel(),
                            "Add frontend framework successful!",
                            "Success"
                    );
                    return;
                }
                if (frontendConfigurationForm.getFrontendGeneration().isSelected()) {
                    frontendGenerationChoiceMade = false;
                    Messages.showInfoMessage(
                            frontendConfigurationForm.getMainPanel(),
                            "Add frontend framework successful!",
                            "Success"
                    );
                    return;
                }
                newProjectGenerationContext.setFrontendLanguage((FrontendLanguage) frontendConfigurationForm.getFrontendLanguageOptions().getSelectedItem());
                newProjectGenerationContext.setFrontendFramework((FrontendFramework) frontendConfigurationForm.getFrontendFrameworkOptions().getSelectedItem());
                updateLayout();
                updateBranding();
                newProjectGenerationContext.getFrontendFramework().setFrontendLayout(this.frontendLayout);
                newProjectGenerationContext.getFrontendFramework().setProjectBranding(this.branding);
                if (newProjectGenerationContext.getFramework() instanceof FrameworkMVC) {
                    ((FrameworkMVC) newProjectGenerationContext.getFramework()).setFrontendLayout(this.frontendLayout);
                    ((FrameworkMVC) newProjectGenerationContext.getFramework()).setProjectBranding(this.branding);

                    if (newProjectGenerationContext.getFramework().getId() == Constantes.Django_ID) {
                        newProjectGenerationContext.setViewsTemplate(((FrameworkMVC) newProjectGenerationContext.getFramework()).findViewsTemplateById(2));
                    } else {
                        newProjectGenerationContext.setViewsTemplate(((FrameworkMVC) newProjectGenerationContext.getFramework()).findViewsTemplateById(1));
                    }
                }
                frontendGenerationChoiceMade = false;
                Messages.showInfoMessage(
                        frontendConfigurationForm.getMainPanel(),
                        "Add frontend framework successful!",
                        "Success"
                );
            }
        }catch (Exception e){
            Messages.showErrorDialog(
                    frontendConfigurationForm.getMainPanel(),
                    e.getMessage(),
                    "Error"
            );
            throw new RuntimeException(e);
        }
    }
    public  void updateLayout(){
        this.frontendLayout.setNavbar((String)frontendConfigurationForm.getNavbarSelect().getSelectedItem());
        this.frontendLayout.setPrimaryColor(frontendConfigurationForm.getPrimaryColorField().getText().trim());
        this.frontendLayout.setSecondaryColor(frontendConfigurationForm.getSecondaryColorField().getText().trim());
//        this.frontendLayout.setAdditionalCss(frontendConfigurationForm.getCssTextArea().getText());
        this.frontendLayout.setAdditionalCss("");

        List<InterfaceLang> selectedLanguages = new ArrayList<>(
                frontendConfigurationForm
                        .getInterfaceLangOptions()
                        .getSelectedValuesList()
        );

        if (selectedLanguages.isEmpty()) {
            selectedLanguages.add(ProjectGenerator.langs.get(1));
        }

        this.frontendLayout.setLangs(selectedLanguages);
    }

    public void updateBranding(){
        if (!frontendConfigurationForm.getLogoLinkField().getText().isEmpty()){
            this.branding.setLogoLink(frontendConfigurationForm.getLogoLinkField().getText());
            this.branding.setLogoFile(null);
            frontendConfigurationForm.getLogoFileField().setEnabled(false);
        }
        else if (frontendConfigurationForm.getLogoFile() != null){
            this.branding.setLogoLink(null);
            this.branding.setLogoFile(frontendConfigurationForm.getLogoFile());
            frontendConfigurationForm.getLogoFileField().setEnabled(true);
        }

        if (!frontendConfigurationForm.getFaviconLinkField().getText().isEmpty()){
            this.branding.setFaviconLink(frontendConfigurationForm.getFaviconLinkField().getText());
            this.branding.setFaviconFile(null);
            frontendConfigurationForm.getFaviconFileField().setEnabled(false);
        }
        else if (frontendConfigurationForm.getFaviconFile() != null){
            this.branding.setFaviconLink(null);
            this.branding.setFaviconFile(frontendConfigurationForm.getFaviconFile());
            frontendConfigurationForm.getFaviconFileField().setEnabled(true);
        }
    }

    @Override
    public boolean validate() throws ConfigurationException {
        try {
            Framework framework = getTargetContext().getFramework();
            if (framework instanceof FrameworkMVC) {
                synchronizeFrontendGeneration(getTargetContext());
                return true;
            }
            if (frontendConfigurationForm.getFrontendGeneration().isSelected()) {
                synchronizeFrontendGeneration(getTargetContext());
                return true;
            }
            if(frontendConfigurationForm.getFrontendLanguageOptions().getSelectedItem() == null){
                throw new ConfigurationException("Please select an appropriate frontend language2");
            }
            else if(frontendConfigurationForm.getFrontendFrameworkOptions().getSelectedItem() == null){
                throw new ConfigurationException("Please select a frontend framework to use for generation");
            }
            frontendLayout.isValid();

            // Validations for FrameworkMVC
            if (framework instanceof FrameworkMVC) {
                validateFrameworkMVCConfiguration((FrameworkMVC) framework);
            }

            synchronizeFrontendGeneration(getTargetContext());
            return true;
        }
        catch (Exception e) {
            throw new ConfigurationException(e.getLocalizedMessage());
        }
    }
    public boolean multivalidate() throws ConfigurationException {
        try {
            ProjectGenerationContext context = getTargetContext();
            if (context.getFramework() instanceof FrameworkMVC) {
                synchronizeFrontendGeneration(context);
                return true;
            }
            if (frontendConfigurationForm.getFrontendGeneration().isSelected()) {
                synchronizeFrontendGeneration(context);
                return true;
            }
            if(frontendConfigurationForm.getFrontendLanguageOptions().getSelectedItem() == null){
                throw new ConfigurationException("Please select an appropriate frontend language");
            }
            else if(frontendConfigurationForm.getFrontendFrameworkOptions().getSelectedItem() == null){
                throw new ConfigurationException("Please select a frontend framework to use for generation");
            }
            Framework framework = context.getFramework();
            if (framework instanceof FrameworkMVC) {
                validateFrameworkMVCConfiguration((FrameworkMVC) framework);
            }

            synchronizeFrontendGeneration(context);
            return true;
        }
        catch (Exception e) {
            throw new ConfigurationException(e.getLocalizedMessage());
        }
    }

    private void validateFrameworkMVCConfiguration(FrameworkMVC frameworkMVC) throws ConfigurationException {
        if (frameworkMVC == null) {
            throw new ConfigurationException("Framework must not be null");
        }
    }

    public void onFrameworkMVCSelected(FrameworkMVC frameworkMVC) {
        if (frameworkMVC == null) {
            throw new IllegalArgumentException("Framework must not be null");
        }
        frontendConfigurationForm.updateFormWithFrameworkMVCOptions(frameworkMVC);
    }

    public void onFrameworkSelected() {
        frontendConfigurationForm.updateFormWithFrontendFrameworkOptions();
        frontendConfigurationForm.updateFormWithWebApiOptions();
    }

    @Override
    public boolean isStepVisible() {
        return isFrontendStepVisible(generationContextManager.getContext());
    }

    public static boolean isFrontendStepVisible(ProjectGenerationContext context) {
        Framework framework = context == null ? null : context.getFramework();
        if (context == null || context.getGenerationProcess() == null
                || !context.getGenerationProcess().isGenerateProjectProcess()) {
            return false;
        }
        return framework instanceof FrameworkMVC
                || Boolean.TRUE.equals(framework != null ? framework.getUseFrontendApp() : null);
    }

    private ProjectGenerationContext getTargetContext() {
        if (!listProjectGenerationContexts.isEmpty()) {
            Object selectedContext = frontendConfigurationForm.getContextList().getSelectedItem();
            if (selectedContext instanceof ProjectGenerationContext context) {
                return context;
            }
            return listProjectGenerationContexts.getFirst();
        }
        return generationContextManager.getContext();
    }

    private void initializeMvcViewsTemplate(ProjectGenerationContext context) {
        if (!(context.getFramework() instanceof FrameworkMVC frameworkMVC)) {
            return;
        }
        if (context.getViewsTemplate() == null) {
            int templateId = frameworkMVC.getId() == Constantes.Django_ID ? 2 : 1;
            context.setViewsTemplate(frameworkMVC.findViewsTemplateById(templateId));
        }
        context.setGenerateViewsTemplates(true);
    }

    private void synchronizeFrontendGeneration(ProjectGenerationContext context) {
        synchronizeFrontendGeneration(context, false);
    }

    private void synchronizeFrontendGeneration(ProjectGenerationContext context, boolean explicitChoice) {
        if (context == null) {
            return;
        }
        boolean generateFrontend = !frontendConfigurationForm.getFrontendGeneration().isSelected();
        if (!generateFrontend || frontendGenerationChoiceMade || explicitChoice) {
            context.setGenerateFrontendApp(generateFrontend);
            if (context.getFramework() instanceof FrameworkMVC) {
                context.setGenerateViewsTemplates(true);
                context.setGenerateFrontendApp(true);
            }
        }
    }
}
