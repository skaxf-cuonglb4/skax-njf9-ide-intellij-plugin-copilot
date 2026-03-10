package com.nexcore.nexcore.ui;

import com.nexcore.nexcore.model.ClassDiagramData;
import com.intellij.openapi.fileEditor.FileEditor;
import com.intellij.openapi.fileEditor.FileEditorPolicy;
import com.intellij.openapi.fileEditor.FileEditorProvider;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NonNls;
import org.jetbrains.annotations.NotNull;

/**
 * Provider for class diagram file editor.
 * This tells IntelliJ how to open ClassDiagramVirtualFile files.
 */
public class ClassDiagramFileEditorProvider implements FileEditorProvider, DumbAware {

    private static final String EDITOR_TYPE_ID = "class-diagram-editor";

    // Store diagram data temporarily
    private static ClassDiagramData currentDiagramData;

    public static void setDiagramData(ClassDiagramData data) {
        currentDiagramData = data;
    }

    @Override
    public boolean accept(@NotNull Project project, @NotNull VirtualFile file) {
        return file instanceof ClassDiagramVirtualFile;
    }

    @Override
    public @NotNull FileEditor createEditor(@NotNull Project project, @NotNull VirtualFile file) {
        return new ClassDiagramFileEditor(project, file, currentDiagramData);
    }

    @Override
    public @NotNull @NonNls String getEditorTypeId() {
        return EDITOR_TYPE_ID;
    }

    @Override
    public @NotNull FileEditorPolicy getPolicy() {
        return FileEditorPolicy.HIDE_DEFAULT_EDITOR;
    }
}

