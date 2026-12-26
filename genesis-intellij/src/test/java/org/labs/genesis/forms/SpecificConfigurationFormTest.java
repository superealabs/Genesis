package org.labs.genesis.forms;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.labs.genesis.config.langage.generator.project.ProjectGenerator;

import java.util.ArrayList;

import static org.assertj.core.api.Assertions.assertThat;

class SpecificConfigurationFormTest {
    private static final int SPRING_REST = 1;
    private static final int DOTNET_REST = 2;
    private static final int SPRING_MVC = 6;

    private SpecificConfigurationForm form;

    @BeforeEach
    void setUp() {
        form = new SpecificConfigurationForm(new ArrayList<>());
        form.initializeForm();
    }

    @ParameterizedTest
    @CsvSource({
            "1, INFO",        // Spring REST
            "6, INFO",        // Spring MVC
            "2, Information", // .NET REST
            "5, Information"  // .NET MVC
    })
    void selectsDeclaredLoggingLevel(int frameworkId, String expected) {
        selectFramework(frameworkId);

        assertThat(form.getLoggingLevelOptions().getSelectedItem()).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"1", "6"})
    void doesNotRecreateTablesByDefault(int frameworkId) {
        selectFramework(frameworkId);

        assertThat(form.getDdlAutoOptions().getSelectedItem()).isEqualTo("none");
    }

    @Test
    void keepsUserChoicesWhenFrameworkIsUnchanged() {
        selectFramework(SPRING_MVC);
        form.getLoggingLevelOptions().setSelectedItem("DEBUG");
        form.getDdlAutoOptions().setSelectedItem("update");

        selectFramework(SPRING_MVC);

        assertThat(form.getLoggingLevelOptions().getSelectedItem()).isEqualTo("DEBUG");
        assertThat(form.getDdlAutoOptions().getSelectedItem()).isEqualTo("update");
    }

    @Test
    void restoresDefaultsWhenFrameworkChanges() {
        selectFramework(SPRING_REST);
        form.getLoggingLevelOptions().setSelectedItem("DEBUG");

        selectFramework(DOTNET_REST);
        assertThat(form.getLoggingLevelOptions().getSelectedItem()).isEqualTo("Information");

        selectFramework(SPRING_REST);
        assertThat(form.getLoggingLevelOptions().getSelectedItem()).isEqualTo("INFO");
    }

    private void selectFramework(int id) {
        form.updateFormWithFramework(ProjectGenerator.frameworks.get(id));
    }
}
