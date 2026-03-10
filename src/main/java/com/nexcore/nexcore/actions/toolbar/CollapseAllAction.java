package com.nexcore.nexcore.actions.toolbar;

import com.intellij.icons.AllIcons;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Toolbar action to collapse all nodes in the tree.
 * Displays a collapse icon button in the toolbar.
 */
public class CollapseAllAction extends AnAction {

    private final Runnable collapseCallback;

    public CollapseAllAction(Runnable collapseCallback) {
        super("Collapse All", "Collapse all tree nodes", AllIcons.Actions.Collapseall);
        this.collapseCallback = collapseCallback;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        if (collapseCallback != null) {
            collapseCallback.run();
        }
    }
}

