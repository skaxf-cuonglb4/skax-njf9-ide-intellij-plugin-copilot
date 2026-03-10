package com.nexcore.nexcore.ui;

import com.nexcore.nexcore.model.ClassDiagramData;
import com.intellij.codeHighlighting.BackgroundEditorHighlighter;
import com.intellij.openapi.fileEditor.FileEditor;
import com.intellij.openapi.fileEditor.FileEditorLocation;
import com.intellij.openapi.fileEditor.FileEditorState;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.Key;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.ui.components.JBScrollPane;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.beans.PropertyChangeListener;

/**
 * Custom file editor that displays the class diagram.
 * This allows the diagram to be shown in an IntelliJ editor tab,
 * just like when you open a Java file.
 */
public class ClassDiagramFileEditor implements FileEditor {

    private final Project project;
    private final VirtualFile virtualFile;
    private final JBScrollPane scrollPane;
    private final ClassDiagramPanel diagramPanel;

    public ClassDiagramFileEditor(@NotNull Project project,
                                  @NotNull VirtualFile virtualFile,
                                  @NotNull ClassDiagramData diagramData) {
        this.project = project;
        this.virtualFile = virtualFile;
        this.diagramPanel = new ClassDiagramPanel(project, diagramData);

        // Wrap in scroll pane for better focus handling
        this.scrollPane = new JBScrollPane(diagramPanel);
        this.scrollPane.setFocusable(true);
        this.scrollPane.setRequestFocusEnabled(true);

        // Make the panel focusable as well
        this.diagramPanel.setFocusable(true);
        this.diagramPanel.setRequestFocusEnabled(true);
    }

    @Override
    public @NotNull JComponent getComponent() {
        return scrollPane;
    }

    @Override
    public @Nullable JComponent getPreferredFocusedComponent() {
        // Return the scroll pane as the focusable component
        // This prevents the "preferredFocusedComponent is null" warning
        return scrollPane;
    }

    @Override
    public @NotNull String getName() {
        return "Class Diagram";
    }

    @Override
    public void setState(@NotNull FileEditorState state) {
        // No state to save
    }

    @Override
    public boolean isModified() {
        return false;
    }

    @Override
    public boolean isValid() {
        return true;
    }

    @Override
    public void addPropertyChangeListener(@NotNull PropertyChangeListener listener) {
        // No properties to listen to
    }

    @Override
    public void removePropertyChangeListener(@NotNull PropertyChangeListener listener) {
        // No properties to listen to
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
        // Clean up if needed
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

