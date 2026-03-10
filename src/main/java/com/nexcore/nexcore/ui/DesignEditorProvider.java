package com.nexcore.nexcore.ui;

import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.fileEditor.FileEditor;
import com.intellij.openapi.fileEditor.FileEditorPolicy;
import com.intellij.openapi.fileEditor.FileEditorProvider;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

/**
 * Provider for custom design editor.
 * Opens design editor in a separate tab (like diagram view).
 */
public class DesignEditorProvider implements FileEditorProvider, DumbAware {

    private static final Logger LOG = Logger.getInstance(DesignEditorProvider.class);
    private static final String EDITOR_TYPE_ID = "design-editor";

    @Override
    public boolean accept(@NotNull Project project, @NotNull VirtualFile file) {
        // Only accept our custom DesignEditorVirtualFile
        boolean accepts = file instanceof DesignEditorVirtualFile;
        LOG.info("DesignEditorProvider.accept() called for file: " + file.getName() + " -> " + accepts);
        return accepts;
    }

    @Override
    public @NotNull FileEditor createEditor(@NotNull Project project, @NotNull VirtualFile file) {
        LOG.info("DesignEditorProvider.createEditor() called for file: " + file.getName());

        if (file instanceof DesignEditorVirtualFile) {
            DesignEditorVirtualFile designFile = (DesignEditorVirtualFile) file;
            return new DesignFileEditor(project, designFile);
        }

        throw new IllegalArgumentException("Expected DesignEditorVirtualFile but got: " + file.getClass());
    }

    @Override
    public @NotNull String getEditorTypeId() {
        return EDITOR_TYPE_ID;
    }

    @Override
    public @NotNull FileEditorPolicy getPolicy() {
        // Hide default editor - we want this to be the only editor for our virtual files
        return FileEditorPolicy.HIDE_DEFAULT_EDITOR;
    }
}

