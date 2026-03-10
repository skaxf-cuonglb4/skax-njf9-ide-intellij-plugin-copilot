package com.nexcore.nexcore.ui;

import com.intellij.openapi.fileTypes.FileType;
import com.intellij.openapi.util.NlsContexts;
import com.intellij.openapi.util.NlsSafe;
import org.jetbrains.annotations.NonNls;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;

/**
 * File type for class diagram virtual files.
 */
public class ClassDiagramFileType implements FileType {

    public static final ClassDiagramFileType INSTANCE = new ClassDiagramFileType();

    @Override
    public @NonNls @NotNull String getName() {
        return "Class Diagram";
    }

    @Override
    public @NlsContexts.Label @NotNull String getDescription() {
        return "Class Diagram View";
    }

    @Override
    public @NlsSafe @NotNull String getDefaultExtension() {
        return "diagram";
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

