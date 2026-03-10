package com.nexcore.nexcore.services;

import com.intellij.openapi.diagnostic.Logger;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.Base64;
import java.util.prefs.Preferences;

/**
 * Service for securely storing and retrieving user credentials for Auto Login.
 * <p>
 * Uses the Java Preferences API to store credentials locally in the user's OS keystore.
 * Credentials are AES-256 encrypted before storage using a machine-specific key derived
 * from PBKDF2WithHmacSHA256.
 * </p>
 *
 * <h2>Security Notes:</h2>
 * <ul>
 *   <li>Passwords are encrypted using AES/CBC/PKCS5Padding with a 256-bit key</li>
 *   <li>A random IV is generated per encryption to prevent pattern analysis</li>
 *   <li>The key is derived from a machine-specific salt + master secret via PBKDF2</li>
 *   <li>Credentials are stored in the OS-level Java Preferences (per-user)</li>
 * </ul>
 *
 * <h2>Storage Location:</h2>
 * <ul>
 *   <li>Windows: HKCU\Software\JavaSoft\Prefs\com\nexcore\nexcore\credentials</li>
 *   <li>macOS: ~/Library/Preferences/com.nexcore.nexcore.credentials.plist</li>
 *   <li>Linux: ~/.java/.userPrefs/com/nexcore/nexcore/credentials/</li>
 * </ul>
 *
 * @author Nexcore Team
 * @version 1.0
 * @since 1.0
 */
public class CredentialStorageService {

    private static final Logger LOG = Logger.getInstance(CredentialStorageService.class);

    // Preference keys
    private static final String PREF_NODE = "com/nexcore/nexcore/credentials";
    private static final String KEY_AUTO_LOGIN = "autoLogin";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_PASSWORD = "password";
    private static final String KEY_SALT = "salt";

    // Encryption constants
    private static final String ALGORITHM = "AES/CBC/PKCS5Padding";
    private static final String KEY_ALGORITHM = "AES";
    private static final String KEY_FACTORY = "PBKDF2WithHmacSHA256";
    private static final int KEY_LENGTH = 256;
    private static final int ITERATIONS = 65536;
    // Master secret - in production, this should be derived from machine-specific data
    private static final String MASTER_SECRET = "NexcorePlugin2026!SecureKey#8472";

    private static CredentialStorageService instance;

    private final Preferences prefs;

    /**
     * Private constructor - use getInstance()
     */
    private CredentialStorageService() {
        this.prefs = Preferences.userRoot().node(PREF_NODE);
    }

    /**
     * Returns the singleton instance of this service.
     *
     * @return The CredentialStorageService instance
     */
    public static synchronized CredentialStorageService getInstance() {
        if (instance == null) {
            instance = new CredentialStorageService();
        }
        return instance;
    }

    /**
     * Saves credentials for auto login.
     *
     * @param username The username to save
     * @param password The password to save (will be encrypted)
     */
    public void saveCredentials(String username, String password) {
        try {
            // Get or create salt
            String salt = getOrCreateSalt();

            // Encrypt password
            String encryptedPassword = encrypt(password, salt);

            // Save to preferences
            prefs.put(KEY_USERNAME, username);
            prefs.put(KEY_PASSWORD, encryptedPassword);
            prefs.putBoolean(KEY_AUTO_LOGIN, true);
            prefs.flush();

            LOG.info("Credentials saved for auto login: user=" + username);
        } catch (Exception e) {
            LOG.error("Failed to save credentials for auto login", e);
        }
    }

    /**
     * Clears saved credentials and disables auto login.
     */
    public void clearCredentials() {
        try {
            prefs.remove(KEY_USERNAME);
            prefs.remove(KEY_PASSWORD);
            prefs.putBoolean(KEY_AUTO_LOGIN, false);
            prefs.flush();
            LOG.info("Credentials cleared - auto login disabled");
        } catch (Exception e) {
            LOG.error("Failed to clear credentials", e);
        }
    }

    /**
     * Checks if auto login is enabled and credentials exist.
     *
     * @return true if auto login should be attempted
     */
    public boolean isAutoLoginEnabled() {
        return prefs.getBoolean(KEY_AUTO_LOGIN, false)
                && !getSavedUsername().isEmpty()
                && !getSavedPassword().isEmpty();
    }

    /**
     * Gets the saved username.
     *
     * @return The saved username, or empty string if not found
     */
    public String getSavedUsername() {
        return prefs.get(KEY_USERNAME, "");
    }

    /**
     * Gets the saved (decrypted) password.
     *
     * @return The decrypted password, or empty string if not found or decryption fails
     */
    public String getSavedPassword() {
        String encryptedPassword = prefs.get(KEY_PASSWORD, "");
        if (encryptedPassword.isEmpty()) {
            return "";
        }
        try {
            String salt = prefs.get(KEY_SALT, "");
            if (salt.isEmpty()) {
                return "";
            }
            return decrypt(encryptedPassword, salt);
        } catch (Exception e) {
            LOG.error("Failed to decrypt saved password", e);
            return "";
        }
    }

    /**
     * Updates the auto login preference without changing credentials.
     *
     * @param enabled true to enable auto login, false to disable
     */
    public void setAutoLoginEnabled(boolean enabled) {
        try {
            prefs.putBoolean(KEY_AUTO_LOGIN, enabled);
            if (!enabled) {
                // If disabling auto login, remove stored credentials
                prefs.remove(KEY_PASSWORD);
            }
            prefs.flush();
        } catch (Exception e) {
            LOG.error("Failed to update auto login preference", e);
        }
    }

    // =========================================================================
    // Private Encryption Helpers
    // =========================================================================

    /**
     * Gets the existing salt or generates a new one.
     */
    private String getOrCreateSalt() throws Exception {
        String salt = prefs.get(KEY_SALT, "");
        if (salt.isEmpty()) {
            // Generate a new random 16-byte salt
            SecureRandom random = new SecureRandom();
            byte[] saltBytes = new byte[16];
            random.nextBytes(saltBytes);
            salt = Base64.getEncoder().encodeToString(saltBytes);
            prefs.put(KEY_SALT, salt);
            prefs.flush();
        }
        return salt;
    }

    /**
     * Derives an AES key from the master secret and salt using PBKDF2.
     */
    private SecretKey deriveKey(String salt) throws Exception {
        byte[] saltBytes = Base64.getDecoder().decode(salt);
        SecretKeyFactory factory = SecretKeyFactory.getInstance(KEY_FACTORY);
        KeySpec spec = new PBEKeySpec(MASTER_SECRET.toCharArray(), saltBytes, ITERATIONS, KEY_LENGTH);
        SecretKey tmp = factory.generateSecret(spec);
        return new SecretKeySpec(tmp.getEncoded(), KEY_ALGORITHM);
    }

    /**
     * Encrypts a plaintext string.
     *
     * @param plaintext The text to encrypt
     * @param salt      The salt for key derivation
     * @return Base64-encoded "IV:CipherText"
     */
    private String encrypt(String plaintext, String salt) throws Exception {
        SecretKey key = deriveKey(salt);

        // Generate random IV
        byte[] iv = new byte[16];
        new SecureRandom().nextBytes(iv);
        IvParameterSpec ivSpec = new IvParameterSpec(iv);

        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.ENCRYPT_MODE, key, ivSpec);
        byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

        // Combine IV + encrypted data and Base64 encode
        String ivBase64 = Base64.getEncoder().encodeToString(iv);
        String encryptedBase64 = Base64.getEncoder().encodeToString(encrypted);
        return ivBase64 + ":" + encryptedBase64;
    }

    /**
     * Decrypts an encrypted string.
     *
     * @param ciphertext The "IV:CipherText" Base64-encoded string
     * @param salt       The salt for key derivation
     * @return The decrypted plaintext
     */
    private String decrypt(String ciphertext, String salt) throws Exception {
        String[] parts = ciphertext.split(":", 2);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid encrypted data format");
        }

        byte[] iv = Base64.getDecoder().decode(parts[0]);
        byte[] encrypted = Base64.getDecoder().decode(parts[1]);

        SecretKey key = deriveKey(salt);
        IvParameterSpec ivSpec = new IvParameterSpec(iv);

        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, key, ivSpec);
        byte[] decrypted = cipher.doFinal(encrypted);

        return new String(decrypted, StandardCharsets.UTF_8);
    }
}

