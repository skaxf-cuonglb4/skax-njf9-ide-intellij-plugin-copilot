package com.nexcore.nexcore.actions;

import com.nexcore.nexcore.services.AuthStateService;
import com.nexcore.nexcore.ui.ConfigurationDialog;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;
import org.jetbrains.annotations.NotNull;

/**
 * Action to show plugin configuration (F05 - Reload Configuration).
 * Only visible when user is authenticated.
 */
public class ConfigurationAction extends AnAction {

    public ConfigurationAction() {
        super("Configuration");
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

        // Open the Configuration dialog with Reload support
        ConfigurationDialog dialog = new ConfigurationDialog(project);
        dialog.show();
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        boolean authenticated = AuthStateService.getInstance().isAuthenticated();
        e.getPresentation().setEnabledAndVisible(project != null && authenticated);
    }
}

