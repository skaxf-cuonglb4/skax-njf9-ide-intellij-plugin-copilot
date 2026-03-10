package com.nexcore.nexcore.ui;

import com.intellij.codeHighlighting.BackgroundEditorHighlighter;
import com.intellij.openapi.fileEditor.FileEditor;
import com.intellij.openapi.fileEditor.FileEditorLocation;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.fileEditor.FileEditorState;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.Key;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBPanel;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.util.ui.JBUI;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.awt.*;
import java.beans.PropertyChangeListener;

/**
 * Custom Design Editor for Java files.
 * Opens in a separate editor tab (not as a second tab on the file).
 */
public class DesignFileEditor implements FileEditor {

    private final Project project;
    private final DesignEditorVirtualFile virtualFile;
    private final JBPanel<?> mainPanel;

    public DesignFileEditor(@NotNull Project project, @NotNull DesignEditorVirtualFile virtualFile) {
        this.project = project;
        this.virtualFile = virtualFile;
        this.mainPanel = createDesignPanel();
    }

    /**
     * Creates the custom design panel UI.
     */
    private JBPanel<?> createDesignPanel() {
        JBPanel<JBPanel<?>> panel = new JBPanel<>(new BorderLayout());
        panel.setBackground(JBColor.WHITE);

        // Header with "Open Source" button
        JBPanel<JBPanel<?>> header = new JBPanel<>(new BorderLayout());
        header.setBackground(JBColor.namedColor("Panel.background", new JBColor(0xF0F0F0, 0x3C3F41)));
        header.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JBLabel titleLabel = new JBLabel("Design Editor: " + virtualFile.getOriginalFile().getName());
        titleLabel.setFont(titleLabel.getFont().deriveFont(16f).deriveFont(Font.BOLD));
        header.add(titleLabel, BorderLayout.WEST);

        // "Open Source" button
        JButton openSourceBtn = new JButton("← Open Source");
        openSourceBtn.addActionListener(e -> openSourceFile());
        header.add(openSourceBtn, BorderLayout.EAST);

        panel.add(header, BorderLayout.NORTH);

        // Main content area
        JBPanel<JBPanel<?>> contentPanel = new JBPanel<>(new BorderLayout());
        contentPanel.setBackground(JBColor.WHITE);

        // Add your custom design components here
        JBPanel<?> designArea = createCustomDesignArea();
        JBScrollPane scrollPane = new JBScrollPane(designArea);
        contentPanel.add(scrollPane, BorderLayout.CENTER);

        panel.add(contentPanel, BorderLayout.CENTER);

        // Make focusable
        panel.setFocusable(true);
        panel.setRequestFocusEnabled(true);

        return panel;
    }

    /**
     * Opens the original source file in the editor.
     */
    private void openSourceFile() {
        FileEditorManager editorManager = FileEditorManager.getInstance(project);
        editorManager.openFile(virtualFile.getOriginalFile(), true);
    }

    /**
     * Creates the custom design area where you can add your UI components.
     * This is where you can implement drag-and-drop, visual editing, etc.
     */
    private JBPanel<?> createCustomDesignArea() {
        JBPanel<JBPanel<?>> designArea = new JBPanel<>(new GridBagLayout());
        designArea.setBackground(JBColor.WHITE);
        designArea.setPreferredSize(new Dimension(800, 600));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.insets = JBUI.insets(20);

        // Example: Add custom design components
        JBLabel infoLabel = new JBLabel("<html><div style='text-align: center;'>" +
                "<h2>Custom Design Editor</h2>" +
                "<p>File: " + virtualFile.getOriginalFile().getName() + "</p>" +
                "<p>Path: " + virtualFile.getOriginalFile().getPath() + "</p>" +
                "<br/>" +
                "<p>This is where you can implement:</p>" +
                "<ul>" +
                "<li>Visual UI Designer</li>" +
                "<li>UML Diagram Editor</li>" +
                "<li>Database Schema Designer</li>" +
                "<li>Form Designer</li>" +
                "<li>API Design Tool</li>" +
                "<li>Any custom design interface</li>" +
                "</ul>" +
                "</div></html>");
        designArea.add(infoLabel, gbc);

        // Add toolbar or palette
        gbc.gridy = 1;
        gbc.insets = JBUI.insets(10, 20, 20, 20);
        JBPanel<?> toolbarPanel = createToolbarPanel();
        designArea.add(toolbarPanel, gbc);

        return designArea;
    }

    /**
     * Creates a toolbar with design tools.
     */
    private JBPanel<?> createToolbarPanel() {
        JBPanel<JBPanel<?>> toolbar = new JBPanel<>(new FlowLayout(FlowLayout.CENTER));
        toolbar.setBackground(JBColor.namedColor("Panel.background", new JBColor(0xFAFAFA, 0x3C3F41)));
        toolbar.setBorder(BorderFactory.createLineBorder(JBColor.GRAY));

        JButton btnAddComponent = new JButton("Add Component");
        JButton btnProperties = new JButton("Properties");
        JButton btnPreview = new JButton("Preview");
        JButton btnExport = new JButton("Export");

        btnAddComponent.addActionListener(e ->
            JOptionPane.showMessageDialog(mainPanel,
                "Add Component clicked!\nImplement your component addition logic here.")
        );

        btnProperties.addActionListener(e ->
            JOptionPane.showMessageDialog(mainPanel,
                "Properties clicked!\nShow property editor here.")
        );

        btnPreview.addActionListener(e ->
            JOptionPane.showMessageDialog(mainPanel,
                "Preview clicked!\nShow preview of the design here.")
        );

        btnExport.addActionListener(e ->
            JOptionPane.showMessageDialog(mainPanel,
                "Export clicked!\nExport design to code/file here.")
        );

        toolbar.add(btnAddComponent);
        toolbar.add(btnProperties);
        toolbar.add(btnPreview);
        toolbar.add(btnExport);

        return toolbar;
    }

    @Override
    public @NotNull JComponent getComponent() {
        return mainPanel;
    }

    @Override
    public @Nullable JComponent getPreferredFocusedComponent() {
        return mainPanel;
    }

    @Override
    public @NotNull String getName() {
        return "Design";
    }

    @Override
    public void setState(@NotNull FileEditorState state) {
        // Handle state if needed
    }

    @Override
    public boolean isModified() {
        return false;
    }

    @Override
    public boolean isValid() {
        return virtualFile.isValid();
    }

    @Override
    public void addPropertyChangeListener(@NotNull PropertyChangeListener listener) {
        // No properties
    }

    @Override
    public void removePropertyChangeListener(@NotNull PropertyChangeListener listener) {
        // No properties
    }

    @Override
    public @Nullable BackgroundEditorHighlighter getBackgroundHighlighter() {
        return null;
    }

    @Override
    public @Nullable FileEditorLocation getCurrentLocation() {
        return null;
    }

    @Override
    public void dispose() {
        // Cleanup if needed
    }

    @Override
    public <T> @Nullable T getUserData(@NotNull Key<T> key) {
        return null;
    }

    @Override
    public <T> void putUserData(@NotNull Key<T> key, @Nullable T value) {
        // No user data
    }

    @Override
    public @NotNull VirtualFile getFile() {
        return virtualFile;
    }
}

