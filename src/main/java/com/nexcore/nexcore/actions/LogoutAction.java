package com.nexcore.nexcore.actions;

import com.nexcore.nexcore.services.AuthStateService;
import com.nexcore.nexcore.services.CredentialStorageService;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * Action to log out the current user (F03).
 * <p>
 * Provides two logout options via a confirmation dialog:
 * <ul>
 *   <li>Logout only – clears session but keeps auto-login credentials</li>
 *   <li>Logout & disable auto login – clears session AND removes saved credentials</li>
 * </ul>
 * Only visible in the NEXCORE menu when user is authenticated.
 * </p>
 *
 * @author Nexcore Team
 * @version 1.0
 * @since 1.0
 */
public class LogoutAction extends AnAction {

    public LogoutAction() {
        super("Logout");
    }

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.EDT;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        if (project == null) return;

        AuthStateService authState = AuthStateService.getInstance();
        if (!authState.isAuthenticated()) return;

        String username = authState.getCurrentUsername();
        boolean autoLoginEnabled = CredentialStorageService.getInstance().isAutoLoginEnabled();

        // Build options
        String[] options;
        if (autoLoginEnabled) {
            options = new String[]{"Logout", "Logout & Disable Auto Login", "Cancel"};
        } else {
            options = new String[]{"Logout", "Cancel"};
        }

        int result = Messages.showDialog(
                project,
                "You are logged in as: " + (username != null ? username : "Unknown") + "\n\nHow would you like to sign out?",
                "Logout",
                options,
                0,
                Messages.getQuestionIcon()
        );

        if (autoLoginEnabled) {
            if (result == 0) {
                // Logout only - keep credentials
                performLogout(false);
            } else if (result == 1) {
                // Logout and disable auto login
                performLogout(true);
            }
            // result == 2 = Cancel, do nothing
        } else {
            if (result == 0) {
                // Simple logout
                performLogout(false);
            }
            // result == 1 = Cancel, do nothing
        }
    }

    /**
     * Performs the logout.
     *
     * @param clearCredentials true to also clear saved auto-login credentials
     */
    private void performLogout(boolean clearCredentials) {
        if (clearCredentials) {
            CredentialStorageService.getInstance().clearCredentials();
        }
        // Clear auth state - the tool window listens to this and returns to login screen
        AuthStateService.getInstance().setUnauthenticated();
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        boolean authenticated = AuthStateService.getInstance().isAuthenticated();
        e.getPresentation().setEnabledAndVisible(project != null && authenticated);
    }
}

