package com.nexcore.nexcore.actions;

import com.nexcore.nexcore.services.AuthStateService;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowManager;
import org.jetbrains.annotations.NotNull;

/**
 * Action to open the Code Assist tool window.
 * Only visible when user is authenticated.
 */
public class CodeAssistAction extends AnAction {

    public CodeAssistAction() {
        super("Code Assist");
    }

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.EDT;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        if (project == null) {
            return;
        }

        ToolWindowManager toolWindowManager = ToolWindowManager.getInstance(project);
        ToolWindow toolWindow = toolWindowManager.getToolWindow("Code Assist");

        if (toolWindow != null) {
            toolWindow.show();
        }
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        // TODO: Re-enable authentication check later
        // boolean authenticated = AuthStateService.getInstance().isAuthenticated();
        // e.getPresentation().setEnabledAndVisible(project != null && authenticated);

        // Always visible during development
        e.getPresentation().setEnabledAndVisible(project != null);
    }
}

