package com.nexcore.nexcore.actions.toolbar;

import com.intellij.icons.AllIcons;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Toolbar action to export the tree structure.
 * Displays an export icon button in the toolbar.
 */
public class ExportTreeAction extends AnAction {

    private final Runnable exportCallback;

    public ExportTreeAction(Runnable exportCallback) {
        super("Export", "Export code structure", AllIcons.ToolbarDecorator.Export);
        this.exportCallback = exportCallback;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        if (exportCallback != null) {
            exportCallback.run();
        }
    }
}

