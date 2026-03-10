package com.nexcore.nexcore.toolwindow;

import com.intellij.notification.NotificationGroupManager;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.progress.Task;
import com.nexcore.nexcore.api.FileDownloadManager;
import com.nexcore.nexcore.callbacks.AuthenticationCallback;
import com.nexcore.nexcore.callbacks.DiagramViewCallback;
import com.nexcore.nexcore.callbacks.LoginCallback;
import com.nexcore.nexcore.callbacks.LogoutCallback;
import com.nexcore.nexcore.config.NexcoreSettings;
import com.nexcore.nexcore.model.ClassDiagramData;
import com.nexcore.nexcore.services.AuthenticationService;
import com.nexcore.nexcore.services.AuthStateService;
import com.nexcore.nexcore.services.CredentialStorageService;
import com.nexcore.nexcore.services.JavaParserService;
import com.nexcore.nexcore.services.PluginConfigurationService;
import com.nexcore.nexcore.ui.*;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiMethod;
import com.intellij.ui.components.JBPanel;

import javax.swing.*;
import java.awt.*;

/**
 * Main controller for the Code Analyzer tool window content.
 * <p>
 * This class manages the lifecycle and state transitions of the tool window.
 * It acts as a mediator between the UI panels (LoginPanel, CodeTreePanel)
 * and the business logic (AuthenticationService).
 * </p>
 *
 * <h2>Why we use this:</h2>
 * <ul>
 *   <li>State Management: Controls which panel (Login vs Code Tree) is displayed</li>
 *   <li>Mediator Pattern: Coordinates communication between components</li>
 *   <li>Single Responsibility: Handles only UI navigation and state</li>
 *   <li>Separation of Concerns: UI panels don't know about each other</li>
 * </ul>
 *
 * <h2>State Diagram:</h2>
 * <pre>
 * [Start] → showLoginPanel()
 *              ↓
 *         [Login Panel]
 *              ↓
 *       User enters credentials
 *              ↓
 *         handleLogin()
 *              ↓
 *      showLoadingPanel()
 *              ↓
 *   AuthenticationService.authenticate()
 *              ↓
 *      ┌──────┴──────┐
 *      ↓             ↓
 *  [Success]     [Failure]
 *      ↓             ↓
 * showSuccessPanel() showLoginPanel()
 *      ↓             (with error)
 * User clicks "Start"
 *      ↓
 * showCodeTreePanel()
 *      ↓
 * [Code Tree]
 *      ↓
 * User clicks Logout
 *      ↓
 * showLoginPanel()
 * </pre>
 *
 * @author Your Team
 * @version 1.0
 * @since 1.0
 */
public class CodeAnalyzerToolWindowContent {

    /**
     * The main container panel that holds either LoginPanel or CodeTreePanel.
     * <p>
     * This panel uses BorderLayout and its content is swapped when
     * transitioning between login and code tree states.
     * </p>
     */
    private final JBPanel<JBPanel<?>> mainPanel;

    /**
     * The IntelliJ Project instance.
     * <p>
     * Needed for:
     * <ul>
     *   <li>Passing to CodeTreePanel for project analysis</li>
     *   <li>Accessing project-specific services</li>
     * </ul>
     * </p>
     */
    private final Project project;

    /**
     * Service for handling user authentication.
     * <p>
     * Created once and reused for all login attempts during the
     * plugin's lifecycle.
     * </p>
     */
    private final AuthenticationService authService;

    /**
     * Reference to the current login panel.
     * <p>
     * Kept as a reference so we can call {@link LoginPanel#showError(String)}
     * when authentication fails. This allows us to display error messages
     * without recreating the panel.
     * </p>
     */
    private LoginPanel currentLoginPanel;

    /**
     * Creates a new CodeAnalyzerToolWindowContent for the specified project.
     * <p>
     * Initializes the main panel and services, then immediately shows
     * the login panel (initial state).
     * </p>
     *
     * @param project The IntelliJ Project (must not be null)
     * @throws IllegalArgumentException if project is null
     */
    public CodeAnalyzerToolWindowContent(Project project) {
        if (project == null) {
            throw new IllegalArgumentException("Project cannot be null");
        }

        this.project = project;
        this.mainPanel = new JBPanel<>(new BorderLayout());
        this.authService = new AuthenticationService();
        this.currentLoginPanel = null;

        // Register listener for auth state changes (handles logout from menu actions)
        AuthStateService.getInstance().addListener(authenticated -> {
            if (!authenticated) {
                // User logged out (e.g. from NEXCORE menu LogoutAction)
                // Return to login screen if we're not already there
                SwingUtilities.invokeLater(() -> {
                    if (currentLoginPanel == null) {
                        showLoginPanel();
                    }
                });
            }
        });

        // Initialize plugin configuration service (F05)
        PluginConfigurationService configService = PluginConfigurationService.getInstance();
        if (configService.isAutoReloadEnabled()) {
            configService.startFileWatcher();
        }

        // Check for auto-login credentials (F02)
        CredentialStorageService credStorage = CredentialStorageService.getInstance();
        if (credStorage.isAutoLoginEnabled()) {
            // Show loading panel and attempt auto login
            showLoadingPanel();
            String savedUser = credStorage.getSavedUsername();
            String savedPass = credStorage.getSavedPassword();
            if (!savedUser.isEmpty() && !savedPass.isEmpty()) {
                attemptAutoLogin(savedUser, savedPass);
            } else {
                showLoginPanel();
            }
        } else {
            // Start with login panel
            showLoginPanel();
        }
    }

    /**
     * Returns the main content panel for the tool window.
     * <p>
     * This method is called by {@link CodeAnalyzerToolWindowFactory}
     * to get the panel to display in the tool window.
     * </p>
     *
     * @return The main JPanel containing either LoginPanel or CodeTreePanel
     */
    public JPanel getContent() {
        return mainPanel;
    }

    /**
     * Shows the login panel.
     * <p>
     * This method:
     * <ol>
     *   <li>Removes any existing content from mainPanel</li>
     *   <li>Creates a new LoginPanel with a callback</li>
     *   <li>Adds the LoginPanel to mainPanel</li>
     *   <li>Refreshes the UI</li>
     * </ol>
     * </p>
     *
     * <h3>When called:</h3>
     * <ul>
     *   <li>On initial load (constructor)</li>
     *   <li>After user clicks Logout</li>
     * </ul>
     */
    private void showLoginPanel() {
        // Clear existing content
        mainPanel.removeAll();

//        showCodeTreePanel();
        // Create login panel with callback
        LoginPanel loginPanel = new LoginPanel(new LoginCallback() {
            @Override
            public void onLogin(String username, String password) {
                handleLogin(username, password);
            }
        });

        // Keep reference for error display
        currentLoginPanel = loginPanel;

        // Add to main panel
        mainPanel.add(loginPanel, BorderLayout.CENTER);

        // Refresh UI
        mainPanel.revalidate();
        mainPanel.repaint();
    }

    /**
     * Handles a login attempt from the LoginPanel.
     * <p>
     * This method:
     * <ol>
     *   <li>Shows the loading panel</li>
     *   <li>Calls AuthenticationService to validate credentials</li>
     *   <li>Provides a callback for authentication result</li>
     *   <li>On success: shows the success panel</li>
     *   <li>On failure: returns to login panel with error</li>
     * </ol>
     * </p>
     *
     * <h3>Threading:</h3>
     * <p>
     * This method is called on the UI thread. The AuthenticationService
     * performs authentication asynchronously and calls the callback on
     * the UI thread when complete.
     * </p>
     *
     * @param username The username entered by the user
     * @param password The password entered by the user
     */
    private void handleLogin(String username, String password) {
        // Capture auto-login preference before switching panels
        boolean autoLogin = currentLoginPanel != null && currentLoginPanel.isAutoLoginChecked();

        // Show loading screen immediately
        showLoadingPanel();

        authService.authenticate(username, password, new AuthenticationCallback() {
            @Override
            public void onAuthenticationComplete(boolean success, String message) {
                if (success) {
                    // Save credentials if auto login was checked (F02)
                    if (autoLogin) {
                        CredentialStorageService.getInstance().saveCredentials(username, password);
                    } else {
                        // Clear any previously saved credentials if unchecked (F03)
                        CredentialStorageService.getInstance().clearCredentials();
                    }
                    // Set authenticated state
                    AuthStateService.getInstance().setAuthenticated(username);

                    // On success: show success screen
                    showSuccessPanel();

                    String baseUrl = NexcoreSettings.getInstance().getBaseUrl(); // wherever you store it
                    startPostLoginDataPrep(baseUrl, username);
                } else {
                    // On failure: return to login panel with error message
                    showLoginPanelWithError(message);
                }
            }
        });
    }


    /** Run BR-5 in background: download/extract/store/update state + notify */
    private void startPostLoginDataPrep(String baseUrl, String userId) {
        ProgressManager.getInstance().run(new Task.Backgroundable(project, "Preparing NEXCORE resources...", false) {
            @Override
            public void run(ProgressIndicator indicator) {
                try {
                    FileDownloadManager mgr = ApplicationManager.getApplication().getService(FileDownloadManager.class);
                    mgr.runAll(baseUrl, userId, indicator);
                } catch (Exception ex) {
                    // Notify failure (short message to user)
                }
            }
        });
    }


    /**
     * Attempts auto-login using saved credentials (F02).
     * Silently shows loading, then navigates to code tree on success,
     * or shows the login panel on failure.
     *
     * @param username The saved username
     * @param password The saved (decrypted) password
     */
    private void attemptAutoLogin(String username, String password) {
        authService.authenticate(username, password, new AuthenticationCallback() {
            @Override
            public void onAuthenticationComplete(boolean success, String message) {
                if (success) {
                    // Set authenticated state
                    AuthStateService.getInstance().setAuthenticated(username);
                    // Skip success panel for auto-login - go straight to code tree
                    showCodeTreePanel();
                } else {
                    // Auto-login failed (e.g. password changed on server) - clear credentials
                    CredentialStorageService.getInstance().clearCredentials();
                    // Show login panel with friendly message
                    showLoginPanel();
                    if (currentLoginPanel != null) {
                        currentLoginPanel.showError("Auto login failed. Please log in manually.");
                    }
                }
            }
        });
    }

    /**
     * Shows the code tree panel.
     * <p>
     * This method:
     * <ol>
     *   <li>Removes the success panel from mainPanel</li>
     *   <li>Creates a new CodeTreePanel with a logout callback</li>
     *   <li>Adds the CodeTreePanel to mainPanel</li>
     *   <li>Refreshes the UI</li>
     * </ol>
     * </p>
     *
     * <h3>When called:</h3>
     * <ul>
     *   <li>After user clicks "Start Using Extension" on success screen</li>
     * </ul>
     */
    private void showCodeTreePanel() {
        // Clear existing content (remove success panel)
        mainPanel.removeAll();

        // Clear login panel reference (no longer needed)
        currentLoginPanel = null;

        // Create code tree panel with logout callback (F03)
        CodeTreePanel codeTreePanel = new CodeTreePanel(project, new LogoutCallback() {
            @Override
            public void onLogout() {
                // Clear authentication state
                AuthStateService.getInstance().setUnauthenticated();

                // F03: Credentials are intentionally KEPT so auto login still works next time.
                // If the user wants to disable auto login, they can uncheck "Auto Login"
                // in the login form and log in again.
                // If the logout was triggered by "Sign Out & Clear Auto Login", credentials
                // are cleared before onLogout() is called (see CodeTreePanel).

                // Return to login screen
                showLoginPanel();
            }
        });

        // Set diagram view callback to enable interactive diagram navigation
        codeTreePanel.setDiagramViewCallback(new DiagramViewCallback() {
            @Override
            public void onShowDiagram(PsiMethod method) {
                // Show interactive diagram panel for single method
                showDiagramView(method);
            }

            @Override
            public void onShowClassDiagram(PsiClass psiClass) {
                // Show interactive diagram panel for entire class
                showClassDiagramView(psiClass);
            }
        });

        // Add to main panel
        mainPanel.add(codeTreePanel, BorderLayout.CENTER);

        // Refresh UI
        mainPanel.revalidate();
        mainPanel.repaint();
    }

    /**
     * Shows the loading panel.
     * <p>
     * Displays a loading screen with spinner while authentication is in progress.
     * Provides a cancel button to return to login screen.
     * </p>
     */
    private void showLoadingPanel() {
        // Clear existing content
        mainPanel.removeAll();

        // Create loading panel with cancel callback
        LoadingPanel loadingPanel = new LoadingPanel(() -> {
            // User clicked cancel - return to login
            showLoginPanel();
        });

        // Add to main panel
        mainPanel.add(loadingPanel, BorderLayout.CENTER);

        // Refresh UI
        mainPanel.revalidate();
        mainPanel.repaint();
    }

    /**
     * Shows the success panel.
     * <p>
     * Displays a success screen after authentication completes successfully.
     * Provides a "Start Using Extension" button to navigate to code tree.
     * </p>
     */
    private void showSuccessPanel() {
        // Clear existing content
        mainPanel.removeAll();

        // Create success panel with start callback
        SuccessPanel successPanel = new SuccessPanel(() -> {
            // User clicked start - show code tree
            showCodeTreePanel();
        });

        // Add to main panel
        mainPanel.add(successPanel, BorderLayout.CENTER);

        // Refresh UI
        mainPanel.revalidate();
        mainPanel.repaint();
    }

    /**
     * Shows the login panel with an error message.
     * <p>
     * Used when authentication fails - returns to login screen
     * and displays the error message.
     * </p>
     *
     * @param errorMessage The error message to display
     */
    private void showLoginPanelWithError(String errorMessage) {
        // Show login panel first
        showLoginPanel();

        // Then show error on it
        if (currentLoginPanel != null) {
            currentLoginPanel.showError(errorMessage);
        }
    }

    /**
     * Disposes resources when the tool window is closed.
     * <p>
     * Call this method to ensure proper cleanup of services and threads.
     * Currently shuts down the AuthenticationService's thread pool.
     * </p>
     */
    public void dispose() {
        if (authService != null) {
            authService.shutdown();
        }
    }

    /**
     * Shows the interactive diagram view for a method.
     * <p>
     * Finds the containing class of the method and opens its class diagram
     * in a new IntelliJ editor tab, just like opening a Java file.
     * The diagram highlights all methods including the one requested.
     * </p>
     *
     * @param method The PSI method to visualize
     */
    public void showDiagramView(PsiMethod method) {
        // Get the containing class of the method and open its diagram as editor tab
        PsiClass containingClass = method.getContainingClass();
        if (containingClass != null) {
            showClassDiagramView(containingClass);
        }
    }

    /**
     * Shows the interactive diagram view for an entire class.
     * <p>
     * Opens the class diagram in a new IntelliJ editor tab,
     * just like when you open a Java file.
     * </p>
     *
     * @param psiClass The PSI class to visualize
     */
    public void showClassDiagramView(PsiClass psiClass) {
        // Parse the class and build diagram data in a background thread
        com.intellij.openapi.application.ApplicationManager.getApplication().executeOnPooledThread(() -> {
            com.intellij.openapi.application.ReadAction.run(() -> {
                // Parse the class
                JavaParserService parserService =
                    new JavaParserService(project);
                ClassDiagramData diagramData = parserService.analyzeClass(psiClass);

                // Set diagram data for the editor provider
                ClassDiagramFileEditorProvider.setDiagramData(diagramData);

                // Create virtual file
                String className = psiClass.getName() != null ? psiClass.getName() : "Unknown";
                ClassDiagramVirtualFile virtualFile = new ClassDiagramVirtualFile(className);

                // Open in editor tab on EDT
                com.intellij.openapi.application.ApplicationManager.getApplication().invokeLater(() -> {
                    com.intellij.openapi.fileEditor.FileEditorManager.getInstance(project)
                        .openFile(virtualFile, true);
                });
            });
        });
    }
}

