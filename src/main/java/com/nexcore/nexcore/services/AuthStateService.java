package com.nexcore.nexcore.services;

import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.wm.WindowManager;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Centralized service for managing user authentication state across the plugin.
 * <p>
 * This service uses the IntelliJ Service API to ensure a single instance exists
 * per application. It tracks whether a user is logged in and notifies listeners
 * when the authentication state changes.
 * </p>
 *
 * <h2>Purpose:</h2>
 * <ul>
 *   <li>Single Source of Truth: Only one place to check if user is authenticated</li>
 *   <li>Observable: Components can register listeners to react to state changes</li>
 *   <li>Thread-Safe: Synchronized methods prevent race conditions</li>
 * </ul>
 *
 * <h2>Usage:</h2>
 * <pre>
 * // Get the service instance
 * AuthStateService service = ApplicationManager.getApplication()
 *     .getService(AuthStateService.class);
 *
 * // Check if user is logged in
 * if (service.isAuthenticated()) {
 *     // Show authenticated features
 * }
 *
 * // Listen to state changes
 * service.addListener(() -> {
 *     if (service.isAuthenticated()) {
 *         // User just logged in
 *     } else {
 *         // User just logged out
 *     }
 * });
 * </pre>
 *
 * @author Your Team
 * @version 1.0
 * @since 1.0
 */
@Service(Service.Level.APP)
public final class AuthStateService {

    private static final Logger LOG = Logger.getInstance(AuthStateService.class);

    /**
     * Current authentication state.
     * volatile ensures visibility across threads.
     */
    private volatile boolean authenticated = false;

    /**
     * Username of the currently logged-in user, or null if not authenticated.
     */
    private volatile String currentUsername = null;

    /**
     * List of listeners that will be notified when authentication state changes.
     */
    private final List<AuthStateListener> listeners = new ArrayList<>();

    /**
     * Gets the singleton instance of this service.
     *
     * @return The AuthStateService instance
     */
    public static AuthStateService getInstance() {
        return ApplicationManager.getApplication().getService(AuthStateService.class);
    }

    /**
     * Checks if a user is currently authenticated.
     *
     * @return true if user is logged in, false otherwise
     */
    public synchronized boolean isAuthenticated() {
        return authenticated;
    }

    /**
     * Gets the username of the currently logged-in user.
     *
     * @return The username, or null if not authenticated
     */
    public synchronized String getCurrentUsername() {
        return currentUsername;
    }

    /**
     * Marks the user as authenticated.
     * <p>
     * This method should be called after successful login.
     * It will notify all registered listeners of the state change.
     * </p>
     *
     * @param username The username of the authenticated user
     */
    public synchronized void setAuthenticated(String username) {
        LOG.info("Setting authenticated state to TRUE for user: " + username);
        this.authenticated = true;
        this.currentUsername = username;
        notifyListeners();

        // Force IntelliJ to refresh all toolbars and menus
        // This ensures the NEXCORE menu appears immediately after login
        ApplicationManager.getApplication().invokeLater(() -> {
            LOG.info("Triggering toolbar and menu refresh after authentication");
            try {
                // Method 1: Try to force repaint the main IDE frame
                for (Window window : Window.getWindows()) {
                    if (window instanceof JFrame && window.isShowing()) {
                        JFrame frame = (JFrame) window;
                        JMenuBar menuBar = frame.getJMenuBar();
                        if (menuBar != null) {
                            LOG.info("Found menu bar, forcing revalidate and repaint");
                            menuBar.revalidate();
                            menuBar.repaint();
                        }
                    }
                }

                // Method 2: Get the action manager and trigger an update
                ActionManager am = ActionManager.getInstance();
                if (am != null) {
                    am.getAction("MainToolBar");
                }
            } catch (Exception e) {
                LOG.warn("Error refreshing toolbar after login", e);
            }
        });
    }

    /**
     * Marks the user as not authenticated (logged out).
     * <p>
     * This method should be called after logout.
     * It will notify all registered listeners of the state change.
     * </p>
     */
    public synchronized void setUnauthenticated() {
        LOG.info("Setting authenticated state to FALSE");
        this.authenticated = false;
        this.currentUsername = null;
        notifyListeners();

        // Force IntelliJ to refresh all toolbars and menus
        // This ensures the NEXCORE menu disappears immediately after logout
        ApplicationManager.getApplication().invokeLater(() -> {
            LOG.info("Triggering toolbar and menu refresh after logout");
            try {
                // Method 1: Try to force repaint the main IDE frame
                for (Window window : Window.getWindows()) {
                    if (window instanceof JFrame && window.isShowing()) {
                        JFrame frame = (JFrame) window;
                        JMenuBar menuBar = frame.getJMenuBar();
                        if (menuBar != null) {
                            LOG.info("Found menu bar, forcing revalidate and repaint");
                            menuBar.revalidate();
                            menuBar.repaint();
                        }
                    }
                }

                // Method 2: Get the action manager and trigger an update
                ActionManager am = ActionManager.getInstance();
                if (am != null) {
                    am.getAction("MainToolBar");
                }
            } catch (Exception e) {
                LOG.warn("Error refreshing toolbar after logout", e);
            }
        });
    }

    /**
     * Adds a listener that will be notified when authentication state changes.
     *
     * @param listener The listener to add
     */
    public synchronized void addListener(AuthStateListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    /**
     * Removes a previously registered listener.
     *
     * @param listener The listener to remove
     */
    public synchronized void removeListener(AuthStateListener listener) {
        listeners.remove(listener);
    }

    /**
     * Notifies all registered listeners that the authentication state has changed.
     */
    private void notifyListeners() {
        // Make a copy to avoid ConcurrentModificationException
        List<AuthStateListener> listenersCopy = new ArrayList<>(listeners);
        for (AuthStateListener listener : listenersCopy) {
            try {
                listener.onAuthStateChanged(authenticated);
            } catch (Exception e) {
                // Log but don't let one listener's exception affect others
                e.printStackTrace();
            }
        }
    }

    /**
     * Functional interface for listening to authentication state changes.
     */
    @FunctionalInterface
    public interface AuthStateListener {
        /**
         * Called when the authentication state changes.
         *
         * @param authenticated true if user is now authenticated, false if logged out
         */
        void onAuthStateChanged(boolean authenticated);
    }
}

