package com.nexcore.nexcore.callbacks;

/**
 * Functional interface for handling logout events.
 * <p>
 * This interface is used when the user clicks the "Logout" button in the
 * CodeTreePanel. It allows the panel to notify its parent (CodeAnalyzerToolWindowContent)
 * to switch back to the login screen.
 * </p>
 *
 * <h2>Why we use this:</h2>
 * <ul>
 *   <li>Decoupling: CodeTreePanel doesn't need to know how to show the login panel</li>
 *   <li>Single Responsibility: Panel only handles logout action, parent handles navigation</li>
 *   <li>Flexibility: Parent can perform additional cleanup before showing login</li>
 * </ul>
 *
 * @author Your Team
 * @version 1.0
 * @since 1.0
 */
@FunctionalInterface
public interface LogoutCallback {

    /**
     * Called when the user requests to logout.
     * <p>
     * This is invoked on the UI thread when the logout button is clicked.
     * The implementer should:
     * <ol>
     *   <li>Clear any cached data or session information</li>
     *   <li>Switch the UI back to the login panel</li>
     * </ol>
     * </p>
     */
    void onLogout();
}

