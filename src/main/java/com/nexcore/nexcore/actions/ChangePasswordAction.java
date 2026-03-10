package com.nexcore.nexcore.actions;

import com.nexcore.nexcore.services.AuthStateService;
import com.nexcore.nexcore.ui.ChangePasswordDialog;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * Action to open the Change Password dialog (F04).
 * Only visible when user is authenticated.
 */
public class ChangePasswordAction extends AnAction {

    public ChangePasswordAction() {
        super("Change Password");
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

        // Only allow when authenticated
        if (!AuthStateService.getInstance().isAuthenticated()) {
            Messages.showWarningDialog(project,
                    "You must be logged in to change your password.",
                    "Not Authenticated");
            return;
        }

        // Open the Change Password dialog
        ChangePasswordDialog dialog = new ChangePasswordDialog(project);
        dialog.show();
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        boolean authenticated = AuthStateService.getInstance().isAuthenticated();
        e.getPresentation().setEnabledAndVisible(project != null && authenticated);
    }
}
