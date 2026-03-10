package com.nexcore.nexcore.callbacks;

/**
 * Functional interface for handling authentication result callbacks.
 * <p>
 * This interface is used to communicate the result of an authentication attempt
 * from the AuthenticationService back to the caller (usually CodeAnalyzerToolWindowContent).
 * It follows the Callback pattern for asynchronous operations.
 * </p>
 *
 * <h2>Why we use this:</h2>
 * <ul>
 *   <li>Async Communication: Allows non-blocking authentication operations</li>
 *   <li>Error Handling: Provides both success/failure status and descriptive messages</li>
 *   <li>UI Updates: Enables the caller to update UI based on authentication result</li>
 * </ul>
 *
 * <h2>Threading:</h2>
 * <p>
 * This callback is ALWAYS invoked on the IntelliJ UI thread (Event Dispatch Thread)
 * using ApplicationManager.getApplication().invokeLater(). This ensures thread-safety
 * when updating Swing components.
 * </p>
 *
 * @author Your Team
 * @version 1.0
 * @since 1.0
 */
@FunctionalInterface
public interface AuthenticationCallback {

    /**
     * Called when authentication completes (either successfully or with an error).
     * <p>
     * This method is invoked on the IntelliJ UI thread (EDT) to ensure safe UI updates.
     * </p>
     *
     * @param success true if authentication succeeded, false otherwise
     * @param message A descriptive message:
     *                - On success: "Login successful" or similar
     *                - On failure: Error message describing what went wrong
     *                Never null or empty.
     */
    void onAuthenticationComplete(boolean success, String message);
}

