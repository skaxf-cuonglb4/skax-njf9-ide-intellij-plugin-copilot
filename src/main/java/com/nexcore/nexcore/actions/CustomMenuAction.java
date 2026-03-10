package com.nexcore.nexcore.actions;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.ui.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * Base action for custom menu items.
 */

public class CustomMenuAction extends AnAction {

    private final String actionName;
    private final String message;


    public CustomMenuAction(String actionName, String message) {
        super(actionName);
        this.actionName = actionName;
        this.message = message;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Messages.showInfoMessage(
            e.getProject(),
            message,
            actionName
        );
    }
}

