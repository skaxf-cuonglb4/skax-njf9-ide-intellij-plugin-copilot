package com.nexcore.nexcore.callbacks;

/**
 * Functional interface for handling login authentication callbacks.
 * <p>
 * This interface is used to decouple the UI layer (LoginPanel) from the
 * business logic layer (AuthenticationService). It follows the Observer pattern
 * where the LoginPanel acts as the subject and CodeAnalyzerToolWindowContent
 * acts as the observer.
 * </p>
 *
 * <h2>Why we use this:</h2>
 * <ul>
 *   <li>Separation of Concerns: LoginPanel doesn't need to know what happens after login</li>
 *   <li>Reusability: LoginPanel can be used with different handlers</li>
 *   <li>Testability: Easy to mock for unit testing</li>
 * </ul>
 *
 * @author Your Team
 * @version 1.0
 * @since 1.0
 */
@FunctionalInterface
public interface LoginCallback {

    /**
     * Called when the user submits login credentials.
     * <p>
     * This method is invoked synchronously on the UI thread (Event Dispatch Thread).
     * The implementer should handle the authentication asynchronously to avoid
     * blocking the UI.
     * </p>
     *
     * @param username The username entered by the user (trimmed, never null)
     * @param password The password entered by the user (never null)
     *
     * @throws IllegalArgumentException if username or password is null
     */
    void onLogin(String username, String password);
}

