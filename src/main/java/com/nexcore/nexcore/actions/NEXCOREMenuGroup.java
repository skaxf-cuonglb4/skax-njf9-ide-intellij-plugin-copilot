package com.nexcore.nexcore.actions;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.DefaultActionGroup;
import org.jetbrains.annotations.NotNull;

/**
 * Custom action group for the NEXCORE menu that hides when user is authenticated.
 * <p>
 * This group wraps all NEXCORE menu items and controls their visibility
 * based on the authentication state. When the user logs out, the entire
 * menu disappears from the menu bar.
 * </p>
 *
 * <h2>Design Pattern:</h2>
 * <p>
 * This uses the Composite pattern from IntelliJ's Action System:
 * <ul>
 *   <li>ActionGroup = Composite (contains child actions)</li>
 *   <li>Child actions = Leaf nodes (DB Assist, IO Assist, etc.)</li>
 *   <li>Menu = Client (renders the tree)</li>
 * </ul>
 * </p>
 *
 * <h2>Important:</h2>
 * <p>
 * Must extend DefaultActionGroup (not ActionGroup) when children are
 * defined in plugin.xml. IntelliJ requires this for proper child management.
 * </p>
 *
 * @author Your Team
 * @version 1.0
 */
public class NEXCOREMenuGroup extends DefaultActionGroup {


    public NEXCOREMenuGroup() {
        super("NEXCORE", true);  // true = popup/submenu
    }

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.EDT;  // EDT for immediate UI updates
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        // TODO: Re-enable authentication check later
        // For now, always show the menu
        // boolean authenticated = AuthStateService.getInstance().isAuthenticated();
        // e.getPresentation().setEnabledAndVisible(authenticated);

        // Always visible during development
        e.getPresentation().setEnabledAndVisible(true);
    }
}

