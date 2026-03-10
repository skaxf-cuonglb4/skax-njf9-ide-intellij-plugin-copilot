package com.nexcore.nexcore.services;

import com.nexcore.nexcore.callbacks.AuthenticationCallback;
import com.intellij.openapi.application.ApplicationManager;
import com.nexcore.nexcore.config.NexcoreSettings;
import com.nexcore.nexcore.config.RestClientFactory;
import com.nexcore.nexcore.dto.AuthRequestDTO;
import com.nexcore.nexcore.dto.AuthResponseDTO;
import io.netty.handler.codec.http.HttpMethod;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Service responsible for authenticating users against an external API.
 * <p>
 * This service currently simulates authentication with a 1-second delay,
 * but is designed to be easily replaced with actual HTTP API calls.
 * All authentication operations are performed asynchronously to prevent
 * blocking the IntelliJ UI thread.
 * </p>
 *
 * <h2>Why we use this:</h2>
 * <ul>
 *   <li>Separation of Concerns: Business logic separated from UI</li>
 *   <li>Async Operations: Non-blocking authentication prevents UI freezing</li>
 *   <li>Testability: Easy to mock for unit tests</li>
 *   <li>Single Responsibility: Handles only authentication, nothing else</li>
 * </ul>
 *
 * <h2>Threading Model:</h2>
 * <p>
 * This service uses a background thread pool for authentication work,
 * then switches back to the IntelliJ UI thread (EDT) for the callback.
 * This is CRITICAL for IntelliJ plugins:
 * </p>
 * <pre>
 * UI Thread → authenticate() called
 *     ↓
 * Background Thread → Network/API call
 *     ↓
 * UI Thread (via ApplicationManager) → Callback invoked
 * </pre>
 *
 * <h2>How to Replace with Real API:</h2>
 * <pre>
 * 1. Add HTTP client dependency to build.gradle:
 *    implementation 'com.squareup.okhttp3:okhttp:4.10.0'
 *
 * 2. Replace the sleep() with actual HTTP call:
 *    OkHttpClient client = new OkHttpClient();
 *    Request request = new Request.Builder()
 *        .url("https://your-api.com/login")
 *        .post(RequestBody.create(...))
 *        .build();
 *    Response response = client.newCall(request).execute();
 * </pre>
 *
 * @author Your Team
 * @version 1.0
 * @since 1.0
 */
public class AuthenticationService {

    /**
     * Thread pool for executing authentication tasks in the background.
     * <p>
     * Using a cached thread pool because authentication requests are:
     * <ul>
     *   <li>Infrequent (only when user logs in)</li>
     *   <li>Short-lived (typically 1-3 seconds)</li>
     *   <li>I/O-bound (network calls)</li>
     * </ul>
     * </p>
     */
    private final ExecutorService executorService;

    private final RestTemplate restTemplate;



    /**
     * Creates a new AuthenticationService with a background thread pool.
     */
    public AuthenticationService() {

        this.restTemplate = RestClientFactory.create(20_000, 60_000, true);
        this.executorService = Executors.newCachedThreadPool(runnable -> {
            Thread thread = new Thread(runnable, "AuthenticationService-Thread");
            thread.setDaemon(true); // Don't prevent JVM shutdown
            return thread;
        });
    }

    /**
     * Authenticates a user with the given credentials.
     * <p>
     * This method returns immediately and performs the authentication
     * asynchronously on a background thread. The callback is invoked on
     * the IntelliJ UI thread when authentication completes.
     * </p>
     *
     * <h3>Current Implementation (Demo):</h3>
     * <ul>
     *   <li>Accepts "admin/admin" as valid credentials</li>
     *   <li>Accepts any username with password "password"</li>
     *   <li>Simulates 1-second network delay</li>
     * </ul>
     *
     * <h3>Thread Safety:</h3>
     * <p>
     * This method is thread-safe and can be called from any thread.
     * The callback is ALWAYS invoked on the UI thread via ApplicationManager.
     * </p>
     *
     * @param username The username to authenticate (must not be null or empty)
     * @param password The password to authenticate (must not be null or empty)
     * @param callback The callback to invoke when authentication completes (must not be null)
     *
     * @throws IllegalArgumentException if any parameter is null or (for credentials) empty
     */
    public void authenticate(
            String username,
            String password,
            AuthenticationCallback callback
    ) {
        // Validate inputs
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username cannot be null or empty");
        }
        if (password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("Password cannot be null or empty");
        }
        if (callback == null) {
            throw new IllegalArgumentException("Callback cannot be null");
        }

        // Execute authentication on background thread
        executorService.submit(() -> {
            try {
                // Simulate network delay (replace with actual API call)
                Thread.sleep(1000);

                // Demo authentication logic
                // TODO: Replace this with actual HTTP API call
                boolean success = authenticateInternal(username, password);
                String message = success
                        ? "Login successful"
                        : "Invalid username or password";

                // CRITICAL: Invoke callback on UI thread
                // This prevents "Not on EDT" exceptions when updating Swing components
                ApplicationManager.getApplication().invokeLater(() -> {
                    callback.onAuthenticationComplete(success, message);
                });

            } catch (InterruptedException e) {
                // Thread was interrupted (e.g., plugin shutdown)
                Thread.currentThread().interrupt();

                ApplicationManager.getApplication().invokeLater(() -> {
                    callback.onAuthenticationComplete(
                            false,
                            "Authentication cancelled"
                    );
                });

            } catch (Exception e) {
                // Unexpected error during authentication
                String errorMessage = "Authentication failed: " + e.getMessage();

                ApplicationManager.getApplication().invokeLater(() -> {
                    callback.onAuthenticationComplete(false, errorMessage);
                });
            }
        });
    }

    /**
     * Internal authentication logic (currently simulated).
     * <p>
     * This method runs on a background thread and performs the actual
     * credential validation. In a real implementation, this would:
     * <ol>
     *   <li>Make an HTTP POST request to your authentication API</li>
     *   <li>Send credentials (preferably encrypted)</li>
     *   <li>Parse the response</li>
     *   <li>Return success/failure based on HTTP status</li>
     * </ol>
     * </p>
     *
     * <h3>Demo Logic:</h3>
     * <ul>
     *   <li>Returns true for username="admin" and password="admin"</li>
     *   <li>Returns true for any username with password="password"</li>
     *   <li>Returns false for all other combinations</li>
     * </ul>
     *
     * @param username The username (already validated as non-null/non-empty)
     * @param password The password (already validated as non-null/non-empty)
     * @return true if authentication succeeded, false otherwise
     */
    private boolean authenticateInternal(String username, String password) {

        NexcoreSettings s = NexcoreSettings.getInstance();
        String baseUrl = s.getBaseUrl();

        String url = baseUrl + "/v1/auth";
        AuthRequestDTO payload = new AuthRequestDTO(username, password);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        // If your API needs headers:
        // headers.setBearerAuth(token);
        // headers.add("X-Api-Key", "abc");

        HttpEntity<AuthRequestDTO> entity = new HttpEntity<>(payload, headers);
        ResponseEntity<AuthResponseDTO> resp;

        try {
            resp =
                    restTemplate.postForEntity(url, entity, AuthResponseDTO.class);

        } catch (Exception ex) {
            // Network/serialization error (no HTTP response)
            AuthResponseDTO ar = new AuthResponseDTO();
            ar.setResult(1004); // map to your “socket error” or similar
            return false;
        }

        int SUCCESS_STATUS = 1003;
        if (!resp.getStatusCode().is2xxSuccessful() || SUCCESS_STATUS == resp.getBody().getResult()) {
            AuthResponseDTO ar = new AuthResponseDTO();
            ar.setResult(1003);
            return true;
        }

        return false;
    }

    /**
     * Shuts down the authentication service and its thread pool.
     * <p>
     * Call this method when the plugin is being unloaded to ensure
     * proper cleanup of background threads.
     * </p>
     *
     * <h3>Note:</h3>
     * <p>
     * Because threads are marked as daemon threads, this is not strictly
     * necessary for JVM shutdown, but it's good practice for clean plugin
     * lifecycle management.
     * </p>
     */
    public void shutdown() {
        executorService.shutdown();
    }
}

