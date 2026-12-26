package org.labs.genesis.wizards;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.labs.genesis.config.ProjectGenerationContext;
import org.labs.genesis.connexion.model.ColumnMetadata;
import org.labs.genesis.connexion.model.RelationParameter;
import org.labs.genesis.connexion.model.TableMetadata;
import org.labs.genesis.context.GenerationContextManager;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;

class RelationshipConfigurationWizardStepTest {
    private static final int FORM_COLUMN = 2;

    private ProjectGenerationContext context;
    private RelationshipConfigurationWizardStep step;

    @BeforeEach
    void setUp() {
        context = new ProjectGenerationContext();
        step = new RelationshipConfigurationWizardStep(new GenerationContextManager(context));
    }

    @Test
    void keepsRelationsWhenGoingBack() {
        selectTables(table("author"), table("book", "author"), table("loan", "book"));
        selectTables(table("author"), table("book", "author"), table("loan", "book"));
        selectTables(table("author"), table("book", "author"), table("loan", "book"));

        assertThat(relations()).containsExactly("author/book", "book/loan");
        assertThat(relationTable().getRowCount()).isEqualTo(2);
    }

    @Test
    void dropsRelationsOfPreviousSelection() {
        selectTables(table("author"), table("book", "author"));
        selectTables(table("client"), table("invoice", "client"));

        assertThat(relations()).containsExactly("client/invoice");
    }

    @Test
    void dropsRelationWhoseForeignKeyNoLongerExists() {
        selectTables(table("author"), table("book", "author"));
        selectTables(table("author"), table("book"));

        assertThat(relations()).isEmpty();
    }

    @Test
    void keepsManualChoicesWhenGoingBack() {
        selectTables(table("author"), table("book", "author"), table("loan", "book"));
        relationTable().setValueAt(false, 0, FORM_COLUMN);
        relationTable().setRowSelectionInterval(1, 1);
        removeButton().doClick();
        step.updateDataModel();

        selectTables(table("author"), table("book", "author"), table("loan", "book"));
        selectTables(table("author"), table("book", "author"), table("loan", "book"), table("fine", "loan"));

        assertThat(relations()).containsExactly("author/book", "loan/fine");
        RelationParameter edited = context.getRelationParameters().getFirst();
        assertThat(edited.getHasForm()).isFalse();
        assertThat(edited.getMandatory()).isFalse();
    }

    /** Reproduit « Next » sur l'étape des tables, puis sur celle des relations. */
    private void selectTables(TableMetadata... tables) {
        context.setEntityTables(List.of(tables));
        step.updateTableSelects(context.splitTableByRelations());
        step.updateDataModel();
    }

    private List<String> relations() {
        return context.getRelationParameters().stream()
                .map(relation -> relation.getParentTable() + "/" + relation.getChildTable())
                .toList();
    }

    private static TableMetadata table(String name, String... referencedTables) {
        List<ColumnMetadata> columns = new ArrayList<>();
        for (String referencedTable : referencedTables) {
            ColumnMetadata column = new ColumnMetadata();
            column.setName(referencedTable + "_id");
            column.setForeign(true);
            column.setReferencedTable(referencedTable);
            columns.add(column);
        }
        TableMetadata table = new TableMetadata();
        table.setTableName(name);
        table.setColumns(columns.toArray(new ColumnMetadata[0]));
        table.setHasFk(!columns.isEmpty());
        return table;
    }

    private JTable relationTable() {
        return find(step.getComponent(), JTable.class, component -> true);
    }

    private JButton removeButton() {
        return find(step.getComponent(), JButton.class, button -> button.getText().startsWith("Remove"));
    }

    private static <T extends Component> T find(Container root, Class<T> type, Predicate<T> filter) {
        for (Component child : root.getComponents()) {
            if (type.isInstance(child) && filter.test(type.cast(child))) {
                return type.cast(child);
            }
            if (child instanceof Container container) {
                T found = find(container, type, filter);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
