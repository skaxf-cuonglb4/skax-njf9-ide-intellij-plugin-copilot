package com.nexcore.nexcore.actions;

import com.nexcore.nexcore.services.AuthStateService;
import com.nexcore.nexcore.services.PluginConfigurationService;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * Action to hot-reload plugin configuration (F05).
 * <p>
 * Re-reads the configuration file at {@code ~/.nexcore/nexcore.properties}
 * and applies the new settings immediately without requiring a restart.
 * </p>
 *
 * <h2>What gets reloaded:</h2>
 * <ul>
 *   <li>Auth server URL</li>
 *   <li>Auth timeout</li>
 *   <li>Log level</li>
 *   <li>Auto-reload preference</li>
 * </ul>
 *
 * @author Nexcore Team
 * @version 1.0
 * @since 1.0
 */
public class ReloadConfigAction extends AnAction {

    public ReloadConfigAction() {
        super("Reload Configuration");
    }

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.EDT;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        if (project == null) return;

        PluginConfigurationService configService = PluginConfigurationService.getInstance();
        boolean success = configService.reloadConfiguration();

        if (success) {
            // Start/stop file watcher based on new setting
            if (configService.isAutoReloadEnabled()) {
                configService.startFileWatcher();
            } else {
                configService.stopFileWatcher();
            }

            Messages.showInfoMessage(
                    project,
                    "Configuration reloaded successfully!\n\n" +
                            "Auth URL: " + configService.getAuthServerUrl() + "\n" +
                            "Timeout: " + configService.getAuthTimeoutSeconds() + "s\n" +
                            "Log Level: " + configService.getLogLevel() + "\n" +
                            "Auto-reload: " + configService.isAutoReloadEnabled(),
                    "Configuration Reloaded"
            );
        } else {
            Messages.showWarningDialog(
                    project,
                    "Could not reload configuration.\n" +
                            "Config file not found or unreadable:\n" +
                            configService.getConfigFilePath() + "\n\n" +
                            "Default values are being used.",
                    "Reload Failed"
            );
        }
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        boolean authenticated = AuthStateService.getInstance().isAuthenticated();
        e.getPresentation().setEnabledAndVisible(project != null && authenticated);
    }
}

