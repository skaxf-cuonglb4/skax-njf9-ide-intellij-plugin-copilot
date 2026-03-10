package com.nexcore.nexcore.ui;

import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.vfs.VirtualFileSystem;
import com.intellij.testFramework.LightVirtualFile;
import org.jetbrains.annotations.NotNull;

import java.io.InputStream;
import java.io.OutputStream;

/**
 * Virtual file for class diagram.
 * This allows us to open the diagram in an IntelliJ editor tab.
 */
public class ClassDiagramVirtualFile extends LightVirtualFile {

    private final String className;

    public ClassDiagramVirtualFile(@NotNull String className) {
        super(className + " - Class Diagram");
        this.className = className;
        setFileType(new ClassDiagramFileType());
        setWritable(false);
    }

    public String getClassName() {
        return className;
    }

    @Override
    public boolean isWritable() {
        return false;
    }
}

