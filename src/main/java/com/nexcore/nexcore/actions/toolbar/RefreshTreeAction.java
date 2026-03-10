package com.nexcore.nexcore.actions.toolbar;

import com.intellij.icons.AllIcons;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Toolbar action to refresh the code structure tree.
 * Displays a refresh icon button in the toolbar.
 */
public class RefreshTreeAction extends AnAction {

    private final Runnable refreshCallback;

    public RefreshTreeAction(Runnable refreshCallback) {
        super("Refresh", "Refresh code structure", AllIcons.Actions.Refresh);
        this.refreshCallback = refreshCallback;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        if (refreshCallback != null) {
            refreshCallback.run();
        }
    }
}

