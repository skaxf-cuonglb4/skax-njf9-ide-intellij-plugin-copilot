package com.nexcore.nexcore.ui;

import com.intellij.openapi.fileTypes.FileType;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;

/**
 * File type for Design Editor virtual files.
 */
public class DesignEditorFileType implements FileType {

    public static final DesignEditorFileType INSTANCE = new DesignEditorFileType();

    @Override
    public @NotNull String getName() {
        return "Design Editor";
    }

    @Override
    public @NotNull String getDescription() {
        return "Design Editor View";
    }

    @Override
    public @NotNull String getDefaultExtension() {
        return "";
    }

    @Override
    public @Nullable Icon getIcon() {
        return null;
    }

    @Override
    public boolean isBinary() {
        return true;
    }
}

