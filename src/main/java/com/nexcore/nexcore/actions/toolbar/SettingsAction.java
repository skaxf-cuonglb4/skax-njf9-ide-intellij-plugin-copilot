package com.nexcore.nexcore.actions.toolbar;

import com.intellij.icons.AllIcons;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Toolbar action to show settings/configuration.
 * Displays a settings icon button in the toolbar.
 */
public class SettingsAction extends AnAction {

    private final Runnable settingsCallback;

    public SettingsAction(Runnable settingsCallback) {
        super("Settings", "Plugin settings", AllIcons.General.Settings);
        this.settingsCallback = settingsCallback;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        if (settingsCallback != null) {
            settingsCallback.run();
        }
    }
}

