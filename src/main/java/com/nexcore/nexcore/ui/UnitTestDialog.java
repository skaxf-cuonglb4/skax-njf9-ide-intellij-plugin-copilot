package com.nexcore.nexcore.ui;

import com.nexcore.nexcore.model.CodeElement;
import com.nexcore.nexcore.services.UnitTestGeneratorService;
import com.intellij.execution.ExecutionException;
import com.intellij.execution.executors.DefaultRunExecutor;
import com.intellij.execution.runners.ExecutionEnvironmentBuilder;
import com.intellij.execution.runners.ProgramRunner;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.openapi.ui.Messages;
import com.intellij.psi.PsiFile;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.ui.components.JBTextField;
import com.intellij.util.ui.JBUI;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Dialog for creating and running unit tests for methods.
 */
public class UnitTestDialog extends DialogWrapper {

    private final Project project;
    private final CodeElement methodElement;
    private final List<CodeElement.MethodParameter> parameters;
    private final List<JBTextField> valueFields;
    private JTextArea testCodeArea;
    private PsiFile generatedTestFile;

    public UnitTestDialog(Project project, CodeElement methodElement) {
        super(project);
        this.project = project;
        this.methodElement = methodElement;
        this.parameters = new ArrayList<>(methodElement.getParameters());
        this.valueFields = new ArrayList<>();

        setTitle("Generate Unit Test for " + extractMethodName(methodElement.getName()));
        setSize(800, 600);
        init();
        updateTestCode();
    }

    @Nullable
    @Override
    protected JComponent createCenterPanel() {
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Title
        JBLabel titleLabel = new JBLabel("Configure Test Parameters");
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 14f));
        mainPanel.add(titleLabel, BorderLayout.NORTH);

        // Split pane for parameters and preview
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.4);

        // Left panel: Parameters
        JPanel parametersPanel = createParametersPanel();
        splitPane.setLeftComponent(new JBScrollPane(parametersPanel));

        // Right panel: Test code preview
        JPanel previewPanel = createPreviewPanel();
        splitPane.setRightComponent(previewPanel);

        mainPanel.add(splitPane, BorderLayout.CENTER);

        return mainPanel;
    }

    /**
     * Creates the parameters input panel.
     */
    private JPanel createParametersPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Test Parameters"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = JBUI.insets(5);

        if (parameters.isEmpty()) {
            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.gridwidth = 2;
            panel.add(new JBLabel("No parameters required"), gbc);
        } else {
            for (int i = 0; i < parameters.size(); i++) {
                CodeElement.MethodParameter param = parameters.get(i);

                // Parameter name label
                gbc.gridx = 0;
                gbc.gridy = i;
                gbc.gridwidth = 1;
                gbc.weightx = 0.0;
                JBLabel nameLabel = new JBLabel(param.getName() + " (" + param.getType() + "):");
                panel.add(nameLabel, gbc);

                // Parameter value field
                gbc.gridx = 1;
                gbc.weightx = 1.0;
                JBTextField valueField = new JBTextField(param.getTestValue());
                valueField.setToolTipText("Enter test value for " + param.getName());

                // Add document listener to update preview
                valueField.getDocument().addDocumentListener(new DocumentListener() {
                    @Override
                    public void insertUpdate(DocumentEvent e) {
                        updateParameter();
                    }

                    @Override
                    public void removeUpdate(DocumentEvent e) {
                        updateParameter();
                    }

                    @Override
                    public void changedUpdate(DocumentEvent e) {
                        updateParameter();
                    }

                    private void updateParameter() {
                        param.setTestValue(valueField.getText());
                        updateTestCode();
                    }
                });

                valueFields.add(valueField);
                panel.add(valueField, gbc);
            }
        }

        // Add filler at the bottom
        gbc.gridx = 0;
        gbc.gridy = parameters.size();
        gbc.gridwidth = 2;
        gbc.weighty = 1.0;
        panel.add(new JPanel(), gbc);

        return panel;
    }

    /**
     * Creates the test code preview panel.
     */
    private JPanel createPreviewPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Test Code Preview"));

        testCodeArea = new JTextArea();
        testCodeArea.setEditable(false);
        testCodeArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        testCodeArea.setTabSize(4);

        JBScrollPane scrollPane = new JBScrollPane(testCodeArea);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    /**
     * Updates the test code preview.
     */
    private void updateTestCode() {
        if (testCodeArea == null) {
            return;
        }

        String methodName = extractMethodName(methodElement.getName());
        String testMethodName = "test" + capitalize(methodName);

        StringBuilder code = new StringBuilder();
        code.append("@Test\n");
        code.append("public void ").append(testMethodName).append("() {\n");
        code.append("    // Arrange\n");
        code.append("    ClassName instance = new ClassName();\n");

        for (CodeElement.MethodParameter param : parameters) {
            String value = param.getTestValue();
            if (value == null || value.isEmpty()) {
                value = getDefaultValue(param.getType());
            }
            code.append("    ").append(param.getType()).append(" ").append(param.getName())
                .append(" = ").append(value).append(";\n");
        }

        code.append("\n    // Act\n");
        code.append("    var result = instance.").append(methodName).append("(");
        for (int i = 0; i < parameters.size(); i++) {
            if (i > 0) code.append(", ");
            code.append(parameters.get(i).getName());
        }
        code.append(");\n\n");

        code.append("    // Assert\n");
        code.append("    assertNotNull(result);\n");
        code.append("}\n");

        testCodeArea.setText(code.toString());
    }

    @Override
    protected Action[] createActions() {
        return new Action[]{
            new DialogWrapperAction("Generate & Run") {
                @Override
                protected void doAction(java.awt.event.ActionEvent e) {
                    generateAndRunTest();
                }
            },
            new DialogWrapperAction("Generate Only") {
                @Override
                protected void doAction(java.awt.event.ActionEvent e) {
                    generateTest();
                    close(OK_EXIT_CODE);
                }
            },
            getCancelAction()
        };
    }

    /**
     * Generates the test file.
     */
    private void generateTest() {
        UnitTestGeneratorService service = new UnitTestGeneratorService(project);
        generatedTestFile = service.generateTestFile(methodElement, parameters);

        if (generatedTestFile != null) {
            ApplicationManager.getApplication().invokeLater(() -> {
                Messages.showInfoMessage(project,
                    "Test file generated successfully!\n\nFile: " + generatedTestFile.getName(),
                    "Test Generated");
            });
        } else {
            ApplicationManager.getApplication().invokeLater(() -> {
                Messages.showErrorDialog(project,
                    "Failed to generate test file. Please check the console for errors.",
                    "Generation Failed");
            });
        }
    }

    /**
     * Generates and runs the test.
     */
    private void generateAndRunTest() {
        generateTest();

        if (generatedTestFile != null) {
            ApplicationManager.getApplication().invokeLater(() -> {
                Messages.showInfoMessage(project,
                    "Test generated successfully!\n\nTo run the test:\n" +
                    "1. Right-click the test file: " + generatedTestFile.getName() + "\n" +
                    "2. Select 'Run test'\n\n" +
                    "Note: Make sure you have JUnit 5 configured in your project.",
                    "Test Ready");
            });
            close(OK_EXIT_CODE);
        }
    }

    /**
     * Extracts method name from signature.
     */
    private String extractMethodName(String signature) {
        int parenIndex = signature.indexOf('(');
        if (parenIndex > 0) {
            return signature.substring(0, parenIndex);
        }
        return signature;
    }

    /**
     * Capitalizes the first letter of a string.
     */
    private String capitalize(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }

    /**
     * Gets default value for a type.
     */
    private String getDefaultValue(String type) {
        switch (type.toLowerCase()) {
            case "int":
            case "integer":
            case "long":
            case "short":
            case "byte":
                return "0";
            case "double":
            case "float":
                return "0.0";
            case "boolean":
                return "false";
            case "char":
            case "character":
                return "'a'";
            case "string":
                return "\"\"";
            default:
                return "null";
        }
    }
}

