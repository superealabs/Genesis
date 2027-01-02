package org.labs.genesis.forms.ui.visualization.configuration;

import com.intellij.icons.AllIcons;
import org.labs.genesis.forms.theme.DashboardTheme;
import org.labs.genesis.forms.renderer.provider.DataProvider;
import org.labs.genesis.forms.ui.common.RoundedBorder;
import org.labs.genesis.forms.ui.common.ScrollableContentPanel;
import org.labs.genesis.forms.ui.visualization.DashboardVisualComponent;
import org.labs.genesis.forms.ui.visualization.configuration.editor.*;
import org.labs.genesis.forms.ui.visualization.model.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.util.*;
import java.util.List;

public class VisualizationConfigurationPanel extends JPanel {

    private static final int EDITOR_HEIGHT = 30;
    private static final int ROW_HEIGHT_MIN = 52;

    private final VisualizationItem item;
    private final DashboardVisualComponent targetComponent;
    private final Runnable onBack;
    private final Runnable onDelete;
    private final ScrollableContentPanel contentPanel;
    private final Map<String, JComponent> editorMap = new HashMap<>();
    private final Map<String, JPanel> rowMap = new HashMap<>();
    private GlobalVisualizationOptionsPanel globalOptionsPanel;

    public VisualizationConfigurationPanel(
            DashboardVisualComponent targetComponent,
            VisualizationItem item,
            Runnable onBack,
            Runnable onDelete
    ) {
        this.item = item;

        this.targetComponent = targetComponent;
        this.onBack = onBack;
        this.onDelete = onDelete;

        setLayout(new BorderLayout());
        setOpaque(false);
        add(createHeader(), BorderLayout.NORTH);

        contentPanel = new ScrollableContentPanel();
        contentPanel.setOpaque(false);
        buildParameters();

        JScrollPane scrollPane = new JScrollPane(contentPanel);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(scrollPane, BorderLayout.CENTER);

        updateConditionalVisibility();
    }

    private void buildParameters() {
        for (VisualizationParameter parameter : item.parameters) {
            if ("limit".equals(parameter.getKey()) || "sort".equals(parameter.getKey()) || "filter".equals(parameter.getKey())) {
                continue;
            }

            JComponent editor = createEditor(parameter);
            editorMap.put(parameter.getKey(), editor);

            bindEditorToConfig(parameter.getKey(), editor);

            JPanel row = createParameterRow(parameter, editor);
            rowMap.put(parameter.getKey(), row);
            contentPanel.add(row);
            contentPanel.add(Box.createVerticalStrut(10));
        }

        globalOptionsPanel = new GlobalVisualizationOptionsPanel(
                org.labs.genesis.forms.ui.visualization.DashboardVisualizationMapper.selectionTargets(
                        targetComponent,
                        targetComponent.getContext()
                )
        );
        globalOptionsPanel.setAggregationVisible(!"Scatter Plot".equals(item.name));
        bindGlobalOptionsToConfig();
        contentPanel.add(createGlobalOptionsSection());
        contentPanel.add(Box.createVerticalGlue());
    }

    private void updateConditionalVisibility() {
        JComponent markerTypeEditor = editorMap.get("markerType");
        JPanel valueColumnRow = rowMap.get("valueColumn");

        if (markerTypeEditor instanceof JComboBox<?> markerTypeCombo && valueColumnRow != null) {
            String selectedType = (String) markerTypeCombo.getSelectedItem();
            boolean isBuffer = "buffer".equalsIgnoreCase(selectedType);
            valueColumnRow.setVisible(isBuffer);
            contentPanel.revalidate();
            contentPanel.repaint();
        }
    }

    private void bindEditorToConfig(String key, JComponent editor) {
        if (targetComponent == null) return;

        if ("title".equals(key) && editor instanceof JTextField titleField) {
            titleField.setText(targetComponent.getTitle());
            titleField.getDocument().addDocumentListener(new DocumentListener() {
                @Override public void insertUpdate(DocumentEvent e) { updateTitle(); }
                @Override public void removeUpdate(DocumentEvent e) { updateTitle(); }
                @Override public void changedUpdate(DocumentEvent e) { updateTitle(); }
                private void updateTitle() { targetComponent.setTitle(titleField.getText()); }
            });
            return;
        }

        if ("markerType".equals(key) && editor instanceof JComboBox<?> markerTypeCombo) {
            String existingMarkerType = targetComponent.getConfigValue(key);
            if (existingMarkerType != null) {
                markerTypeCombo.setSelectedItem(existingMarkerType);
            }
            markerTypeCombo.addActionListener(e -> {
                targetComponent.updateConfig(key, markerTypeCombo.getSelectedItem());
                updateConditionalVisibility();
            });
            return;
        }

        if ("columns".equals(key) && editor instanceof ColumnsEditorPanel columnsPanel) {
            Object existingColumns = targetComponent.getConfigObject(key);
            if (existingColumns instanceof List<?> columnsList) {
                List<String> restoredColumns = new ArrayList<>();
                for (Object column : columnsList) {
                    if (column instanceof String value) {
                        restoredColumns.add(value);
                    }
                }
                if (!restoredColumns.isEmpty()) {
                    columnsPanel.setColumns(restoredColumns);
                }
            }

            Object existingHeaders = targetComponent.getConfigObject("columnsHeaders");
            if (existingHeaders instanceof Map<?, ?> headersMap) {

                Map<String, String> restoredHeaders = new HashMap<>();

                for (Map.Entry<?, ?> entry : headersMap.entrySet()) {

                    Object headerKey = entry.getKey();
                    Object value = entry.getValue();

                    if (headerKey instanceof String hKey &&
                            value instanceof String val) {

                        restoredHeaders.put(hKey, val);
                    }
                }

                columnsPanel.setHeaders(restoredHeaders);
            }

            // MODIFICATION ICI : Stocker à la fois les colonnes ET les en-têtes
            columnsPanel.setColumnsChangeListener(() -> {
                // Stocker les colonnes pour la requête SQL
                targetComponent.updateConfig(key, columnsPanel.getColumns());

                // Stocker les en-têtes séparément
                Map<String, String> headersMap = columnsPanel.getColumnsWithHeaders();
                targetComponent.updateConfig("columnsHeaders", headersMap);
                refreshSelectionTargets();
            });
            return;
        }

        // Gestion de l'éditeur "colonne ou formule" utilisé SEUL (hors ColumnsEditorPanel).
        // C'est ici, et ici seulement, que ColumnOrFormulaRow est relié à targetComponent :
        // le composant lui-même reste totalement ignorant de cette notion.
        if (editor instanceof ColumnOrFormulaRow row) {
            String existingValue = targetComponent.getConfigValue(key);
            if (existingValue != null && !existingValue.isEmpty()) {
                row.restoreValue(existingValue);
            }
            row.setChangeListener(() -> {
                targetComponent.updateConfig(key, row.getStorageValue());
                refreshSelectionTargets();
            });
            return;
        }

        if ("limit".equals(key) && editor instanceof OptionalNumberEditor optionalNumberEditor) {
            Object existingLimit = targetComponent.getConfigValue(key);
            if (existingLimit != null) {
                optionalNumberEditor.setValue(existingLimit);
            }
            optionalNumberEditor.setValueChangeListener(value -> targetComponent.updateConfig(key, value));
            return;
        }

        if (editor instanceof ColumnDropField columnDropField) {
            String existingColumn = targetComponent.getConfigValue(key);
            if (existingColumn != null && !existingColumn.isEmpty()) {
                columnDropField.restoreValue(existingColumn);
            }
            columnDropField.setColumnChangeListener(value -> {
                targetComponent.updateConfig(key, value);
                refreshSelectionTargets();
            });
            return;
        }

        if (editor instanceof JTextField textField) {
            String existingValue = targetComponent.getConfigValue(key);
            if (existingValue != null) {
                textField.setText(existingValue);
            }
            textField.getDocument().addDocumentListener(new DocumentListener() {
                @Override public void insertUpdate(DocumentEvent e) { updateValue(); }
                @Override public void removeUpdate(DocumentEvent e) { updateValue(); }
                @Override public void changedUpdate(DocumentEvent e) { updateValue(); }
                private void updateValue() { targetComponent.updateConfig(key, textField.getText()); }
            });
        } else if (editor instanceof JComboBox<?> comboBox) {
            String existingValue = targetComponent.getConfigValue(key);
            if (existingValue != null) {
                comboBox.setSelectedItem(existingValue);
            }
            comboBox.addActionListener(e -> {
                targetComponent.updateConfig(key, comboBox.getSelectedItem());
                if ("xAggregation".equals(key) || "yAggregation".equals(key)) {
                    refreshSelectionTargets();
                }
            });
        } else if (editor instanceof JSpinner spinner) {
            Object existingValue = targetComponent.getConfigObject(key);
            if (existingValue instanceof Number number) {
                spinner.setValue(number.intValue());
            } else if (existingValue != null) {
                try {
                    spinner.setValue(Integer.parseInt(existingValue.toString()));
                } catch (NumberFormatException ignored) {
                    // Conserver la valeur par défaut du spinner.
                }
            }

            spinner.addChangeListener(
                    e -> targetComponent.updateConfig(
                            key,
                            spinner.getValue()
                    )
            );
        }
    }

    private JComponent createHeader() {
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBorder(new EmptyBorder(8, 10, 10, 10));

        JPanel titleRow = new JPanel(new BorderLayout(8, 0));
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton backButton = createBackButton();
        JLabel title = new JLabel(item.name);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 13f));
        title.setForeground(DashboardTheme.TEXT);

        titleRow.add(backButton, BorderLayout.WEST);
        titleRow.add(title, BorderLayout.CENTER);

        header.add(titleRow);

        if (onDelete != null) {
            header.add(Box.createVerticalStrut(8));
            header.add(createDeleteButton());
        }

        return header;
    }

    private JButton createBackButton() {
        JButton backButton = new JButton(AllIcons.Actions.Back);
        backButton.setBorderPainted(false);
        backButton.setContentAreaFilled(false);
        backButton.setFocusPainted(false);
        backButton.setFocusable(false);
        backButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        backButton.setToolTipText("Back");
        backButton.addActionListener(e -> onBack.run());
        return backButton;
    }

    private JButton createDeleteButton() {
        JButton button = new JButton();
        button.setLayout(new BorderLayout(6, 0));

        JLabel icon = new JLabel(AllIcons.Actions.Cancel);
        JLabel text = new JLabel("Delete");
        text.setForeground(DashboardTheme.TEXT_SECONDARY);
        text.setFont(text.getFont().deriveFont(Font.PLAIN, 11f));

        button.add(icon, BorderLayout.WEST);
        button.add(text, BorderLayout.CENTER);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DashboardTheme.BORDER_SUBTLE, 1),
                new EmptyBorder(5, 8, 5, 8)
        ));
        button.setBackground(DashboardTheme.SURFACE_2);
        button.setContentAreaFilled(true);
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setFocusable(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setToolTipText("Delete this visualization from the canvas");
        button.addActionListener(e -> onDelete.run());

        Dimension preferred = button.getPreferredSize();
        Dimension fitSize = new Dimension(preferred.width, 32);
        button.setPreferredSize(fitSize);
        button.setMinimumSize(fitSize);
        button.setMaximumSize(fitSize);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);

        return button;
    }

    private JPanel createParameterRow(VisualizationParameter parameter, JComponent editor) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(0, 10, 0, 10));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel labelRow = new JPanel(new BorderLayout());
        labelRow.setOpaque(false);
        labelRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        labelRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));

        JLabel label = new JLabel(parameter.getLabel());
        label.setForeground(DashboardTheme.TEXT);
        label.setFont(label.getFont().deriveFont(11f));
        labelRow.add(label, BorderLayout.WEST);

        editor.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(labelRow);
        panel.add(Box.createVerticalStrut(5));
        panel.add(editor);

        return panel;
    }

    private JPanel createGlobalOptionsSection() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(0, 10, 0, 10));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);

        if (globalOptionsPanel == null) {
            globalOptionsPanel = new GlobalVisualizationOptionsPanel();
        }

        panel.add(globalOptionsPanel);
        return panel;
    }

    private void bindGlobalOptionsToConfig() {
        if (globalOptionsPanel == null || targetComponent == null) {
            return;
        }

        Object globalLimit = targetComponent.getConfigObject("limit");
        Object globalAggregation = targetComponent.getConfigObject("aggregation");
        Object globalSortColumn = targetComponent.getConfigObject("sortColumn");
        Object globalSortSelectionAlias = targetComponent.getConfigObject("sortSelectionAlias");
        Object globalSortSelectionSignature = targetComponent.getConfigObject("sortSelectionSignature");
        Object globalSortDirection = targetComponent.getConfigObject("sortDirection");
        Object globalFilters = targetComponent.getConfigObject("filters");

        if (globalLimit != null) {
            globalOptionsPanel.setLimitValue(globalLimit);
        }
        if (globalAggregation != null) {
            globalOptionsPanel.setAggregation(globalAggregation.toString());
        }
        if (globalSortColumn != null) {
            globalOptionsPanel.setSortColumn(globalSortColumn.toString());
        }
        if (globalSortSelectionAlias != null) {
            globalOptionsPanel.setSortSelectionAlias(
                    globalSortSelectionAlias.toString(),
                    globalSortSelectionSignature == null ? null : globalSortSelectionSignature.toString()
            );
        }
        if (globalSortDirection != null) {
            globalOptionsPanel.setSortDirection(globalSortDirection.toString());
        }
        if (globalFilters != null && globalFilters instanceof List<?> list) {
            List<VisualizationFilterCondition> conditions = new ArrayList<>();
            for (Object item : list) {
                if (item instanceof VisualizationFilterCondition condition) {
                    conditions.add(condition);
                }
            }
            globalOptionsPanel.setFilters(conditions);
        }

        for (VisualizationParameter parameter : item.parameters) {
            String legacyLimitKey = parameter.getKey() + ".limit";
            String legacySortKey = parameter.getKey() + ".sort";
            String legacyFilterKey = parameter.getKey() + ".filter";

            Object legacyLimit = targetComponent.getConfigObject(legacyLimitKey);
            Object legacySort = targetComponent.getConfigObject(legacySortKey);
            Object legacyFilter = targetComponent.getConfigObject(legacyFilterKey);

            if (legacyLimit != null && globalLimit == null) {
                globalOptionsPanel.setLimitValue(legacyLimit);
            }
            if (legacySort != null && (globalSortDirection == null || globalSortColumn == null)) {
                globalOptionsPanel.setSortDirection(legacySort.toString());
            }
            if (legacyFilter != null && globalFilters == null) {
                globalOptionsPanel.setFilters(Collections.singletonList(new VisualizationFilterCondition("", "is", legacyFilter.toString())));
            }
        }

        globalOptionsPanel.setChangeListener(() -> {
            targetComponent.updateGlobalConfig(
                    globalOptionsPanel.getLimitValue(),
                    globalOptionsPanel.getAggregation(),
                    globalOptionsPanel.getSortColumn(),
                    globalOptionsPanel.getSortDirection(),
                    globalOptionsPanel.getSortSelectionAlias(),
                    globalOptionsPanel.getSortSelectionSignature(),
                    globalOptionsPanel.getFilters()
            );
            refreshSelectionTargets();
        });
    }

    private void refreshSelectionTargets() {
        if (globalOptionsPanel == null) {
            return;
        }
        globalOptionsPanel.refreshSelectionTargets(
                org.labs.genesis.forms.ui.visualization.DashboardVisualizationMapper.selectionTargets(
                        targetComponent,
                        targetComponent.getContext()
                )
        );
    }

    private JComponent createEditor(VisualizationParameter parameter) {
        if ("xAggregation".equals(parameter.getKey()) || "yAggregation".equals(parameter.getKey())) {
            JComboBox<String> combo = new JComboBox<>(DataProvider.AGGREGATIONS);
            styleCombo(combo);
            return combo;
        }
        if ("markerType".equals(parameter.getKey()) && parameter.getType() == VisualizationParameterType.TEXT) {
            return createMarkerTypeEditor();
        }

        return switch (parameter.getType()) {
            case TEXT -> createTextEditor();
            case NUMBER -> createNumberEditor(parameter.getKey());
            case DB_COLUMN -> createColumnEditor();
            case FORMULA -> createFormulaEditor();
            case DB_COLUMN_OR_FORMULA -> createColumnOrFormulaEditor(parameter);
            case SORT -> createSortEditor();
            case COLUMNS -> createColumnsEditor();
            case CONDITION -> createConditionEditor();
        };
    }

    private JComponent createMarkerTypeEditor() {
        JComboBox<String> combo = new JComboBox<>(new String[]{"pin", "buffer"});
        combo.setSelectedItem("pin");
        combo.setForeground(DashboardTheme.TEXT);
        combo.setBackground(DashboardTheme.SURFACE_2);
        setFixedHeight(combo, EDITOR_HEIGHT);
        return combo;
    }

    private JComponent createTextEditor() {
        JTextField field = new JTextField();
        styleField(field);
        return field;
    }

    private JComponent createNumberEditor(String key) {

        if ("limit".equals(key)) {
            return new OptionalNumberEditor();
        }

        int defaultValue = key != null && key.startsWith("decimals") ? 0 : 10;

        JSpinner spinner = new JSpinner(new SpinnerNumberModel(defaultValue, 0, Integer.MAX_VALUE, 1));

        setFixedHeight(spinner, EDITOR_HEIGHT);

        return spinner;
    }

    private JComponent createColumnEditor() {
        return new ColumnDropField();
    }

    private JComponent createFormulaEditor() {
        JTextField field = new JTextField();
        field.putClientProperty("JTextField.placeholderText", "Enter formula...");
        styleField(field);
        return field;
    }

    private JComponent createColumnOrFormulaEditor(VisualizationParameter parameter) {
        return new ColumnOrFormulaRow(parameter);
    }

    private JComponent createSortEditor() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);

        ColumnDropField column = new ColumnDropField();
        column.setAlignmentX(Component.LEFT_ALIGNMENT);
        column.setMaximumSize(new Dimension(Integer.MAX_VALUE, EDITOR_HEIGHT));

        JComboBox<String> direction = new JComboBox<>(new String[]{"Ascending", "Descending"});
        styleCombo(direction);
        direction.setAlignmentX(Component.LEFT_ALIGNMENT);
        direction.setMaximumSize(new Dimension(Integer.MAX_VALUE, EDITOR_HEIGHT));

        panel.add(column);
        panel.add(Box.createVerticalStrut(6));
        panel.add(direction);

        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, panel.getPreferredSize().height));
        return panel;
    }

    private JComponent createColumnsEditor() {
        return new ColumnsEditorPanel();
    }

    private JComponent createConditionEditor() {
        JTextField field = new JTextField();
        field.putClientProperty("JTextField.placeholderText", "Ex: total > 100 AND status = 'active'");
        styleField(field);
        return field;
    }

    private void styleField(JTextField field) {
        field.setForeground(DashboardTheme.TEXT);
        field.setCaretColor(DashboardTheme.TEXT);
        field.setBackground(DashboardTheme.SURFACE_2);
        setFixedHeight(field, EDITOR_HEIGHT);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DashboardTheme.BORDER_SUBTLE, 1),
                new EmptyBorder(0, 8, 0, 8)
        ));
    }

    private void styleCombo(JComboBox<?> combo) {
        combo.setForeground(DashboardTheme.TEXT);
        combo.setBackground(DashboardTheme.SURFACE_2);
        setFixedHeight(combo, EDITOR_HEIGHT);
    }

    private void setFixedHeight(JComponent component, int height) {
        Dimension preferred = component.getPreferredSize();
        component.setPreferredSize(new Dimension(preferred.width, height));
        component.setMinimumSize(new Dimension(0, height));
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
    }
}