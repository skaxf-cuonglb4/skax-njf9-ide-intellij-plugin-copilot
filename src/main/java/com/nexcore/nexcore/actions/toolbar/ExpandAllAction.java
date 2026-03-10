package com.nexcore.nexcore.actions.toolbar;

import com.intellij.icons.AllIcons;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Toolbar action to expand all nodes in the tree.
 * Displays an expand icon button in the toolbar.
 */
public class ExpandAllAction extends AnAction {

    private final Runnable expandCallback;

    public ExpandAllAction(Runnable expandCallback) {
        super("Expand All", "Expand all tree nodes", AllIcons.Actions.Expandall);
        this.expandCallback = expandCallback;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        if (expandCallback != null) {
            expandCallback.run();
        }
    }
}

