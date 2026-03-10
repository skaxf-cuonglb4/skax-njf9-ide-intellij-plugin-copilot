package com.nexcore.nexcore.ui;

import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.testFramework.LightVirtualFile;
import org.jetbrains.annotations.NotNull;

/**
 * Virtual file for Design Editor view.
 * This allows the design editor to be opened in its own editor tab.
 */
public class DesignEditorVirtualFile extends LightVirtualFile {

    private final VirtualFile originalFile;

    public DesignEditorVirtualFile(@NotNull VirtualFile originalFile) {
        super(originalFile.getNameWithoutExtension() + " - Design Editor");
        this.originalFile = originalFile;
        setFileType(DesignEditorFileType.INSTANCE);
        setWritable(false);
    }

    /**
     * Gets the original Java source file.
     */
    public VirtualFile getOriginalFile() {
        return originalFile;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DesignEditorVirtualFile)) return false;
        DesignEditorVirtualFile that = (DesignEditorVirtualFile) o;
        return originalFile.equals(that.originalFile);
    }

    @Override
    public int hashCode() {
        return originalFile.hashCode();
    }
}

