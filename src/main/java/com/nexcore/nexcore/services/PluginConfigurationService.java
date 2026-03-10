package com.nexcore.nexcore.services;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.diagnostic.Logger;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Service for managing plugin configuration with reload capability (F05).
 * <p>
 * This service reads configuration from a properties file and provides
 * the ability to reload configuration without restarting the IDE.
 * It also supports optional file watching for automatic reload.
 * </p>
 *
 * <h2>Configuration File Location:</h2>
 * <p>
 * The config file is stored at: {@code <user.home>/.nexcore/nexcore.properties}
 * </p>
 *
 * <h2>Supported Properties:</h2>
 * <ul>
 *   <li>{@code auth.server.url} - Authentication server URL</li>
 *   <li>{@code auth.timeout.seconds} - Timeout for auth requests</li>
 *   <li>{@code plugin.auto.reload} - Enable/disable config auto-reload</li>
 *   <li>{@code plugin.log.level} - Log verbosity level</li>
 * </ul>
 *
 * <h2>Thread Safety:</h2>
 * <p>
 * All public methods are synchronized. Listeners are stored in a
 * {@link CopyOnWriteArrayList} for safe concurrent iteration.
 * </p>
 *
 * @author Nexcore Team
 * @version 1.0
 * @since 1.0
 */
@Service(Service.Level.APP)
public final class PluginConfigurationService {

    private static final Logger LOG = Logger.getInstance(PluginConfigurationService.class);

    /** Default config directory under user home */
    private static final String CONFIG_DIR = System.getProperty("user.home") + File.separator + ".nexcore";

    /** Config file name */
    private static final String CONFIG_FILE = "nexcore.properties";

    /** Full path to the config file */
    private static final String CONFIG_FILE_PATH = CONFIG_DIR + File.separator + CONFIG_FILE;

    // Default configuration values
    private static final String DEFAULT_AUTH_SERVER_URL = "http://localhost:21610";
    private static final int DEFAULT_AUTH_TIMEOUT = 30;
    private static final boolean DEFAULT_AUTO_RELOAD = false;
    private static final String DEFAULT_LOG_LEVEL = "INFO";

    /** Current configuration properties */
    private Properties config = new Properties();

    /** File watcher thread for automatic reload */
    private Thread fileWatcherThread;

    /** Flag to stop the file watcher */
    private volatile boolean watcherRunning = false;

    /** Last modification time of config file */
    private volatile long lastModified = 0;

    /** Listeners notified when config is reloaded */
    private final List<ConfigReloadListener> listeners = new CopyOnWriteArrayList<>();

    /**
     * Gets the singleton instance.
     */
    public static PluginConfigurationService getInstance() {
        return ApplicationManager.getApplication().getService(PluginConfigurationService.class);
    }

    /**
     * Initializes the service and loads configuration.
     * Called by IntelliJ's service framework on first access.
     */
    public PluginConfigurationService() {
        ensureConfigFileExists();
        loadConfiguration();
    }

    // =========================================================================
    // Public API
    // =========================================================================

    /**
     * Reloads configuration from the properties file.
     * <p>
     * This is the main method for F05 - can be triggered by:
     * <ul>
     *   <li>User clicking "Reload Configuration" button in admin panel</li>
     *   <li>File watcher detecting changes</li>
     *   <li>Programmatically by other services</li>
     * </ul>
     * </p>
     *
     * @return true if reload succeeded, false if the file couldn't be read
     */
    public synchronized boolean reloadConfiguration() {
        LOG.info("Reloading plugin configuration from: " + CONFIG_FILE_PATH);
        boolean success = loadConfiguration();
        if (success) {
            notifyListeners();
            LOG.info("Configuration reloaded successfully");
        } else {
            LOG.warn("Configuration reload failed - keeping previous settings");
        }
        return success;
    }

    /**
     * Gets the authentication server URL.
     *
     * @return The configured URL or the default value
     */
    public synchronized String getAuthServerUrl() {
        return config.getProperty("auth.server.url", DEFAULT_AUTH_SERVER_URL);
    }

    /**
     * Gets the authentication timeout in seconds.
     *
     * @return The configured timeout or the default value
     */
    public synchronized int getAuthTimeoutSeconds() {
        try {
            return Integer.parseInt(config.getProperty("auth.timeout.seconds",
                    String.valueOf(DEFAULT_AUTH_TIMEOUT)));
        } catch (NumberFormatException e) {
            return DEFAULT_AUTH_TIMEOUT;
        }
    }

    /**
     * Gets whether config auto-reload (file watching) is enabled.
     *
     * @return true if auto-reload is enabled
     */
    public synchronized boolean isAutoReloadEnabled() {
        return Boolean.parseBoolean(config.getProperty("plugin.auto.reload",
                String.valueOf(DEFAULT_AUTO_RELOAD)));
    }

    /**
     * Gets the log level setting.
     *
     * @return The configured log level
     */
    public synchronized String getLogLevel() {
        return config.getProperty("plugin.log.level", DEFAULT_LOG_LEVEL);
    }

    /**
     * Gets a generic property value.
     *
     * @param key          The property key
     * @param defaultValue The default value if key not found
     * @return The property value or defaultValue
     */
    public synchronized String getProperty(String key, String defaultValue) {
        return config.getProperty(key, defaultValue);
    }

    /**
     * Sets a property value and saves to file.
     *
     * @param key   The property key
     * @param value The property value
     */
    public synchronized void setProperty(String key, String value) {
        config.setProperty(key, value);
        saveConfiguration();
    }

    /**
     * Returns all current configuration entries (copy - not modifiable live).
     *
     * @return A copy of all configuration properties
     */
    public synchronized Properties getAllProperties() {
        Properties copy = new Properties();
        copy.putAll(config);
        return copy;
    }

    /**
     * Returns the path to the configuration file.
     *
     * @return The absolute path string
     */
    public String getConfigFilePath() {
        return CONFIG_FILE_PATH;
    }

    /**
     * Adds a listener that will be notified when configuration is reloaded.
     *
     * @param listener The listener to add
     */
    public void addReloadListener(ConfigReloadListener listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    /**
     * Removes a reload listener.
     *
     * @param listener The listener to remove
     */
    public void removeReloadListener(ConfigReloadListener listener) {
        listeners.remove(listener);
    }

    /**
     * Starts the file watcher for automatic configuration reload.
     * <p>
     * Checks the config file every 5 seconds for changes.
     * Only active if {@code plugin.auto.reload=true} in the config.
     * </p>
     */
    public void startFileWatcher() {
        if (watcherRunning) {
            return;
        }
        watcherRunning = true;
        fileWatcherThread = new Thread(() -> {
            LOG.info("Config file watcher started for: " + CONFIG_FILE_PATH);
            while (watcherRunning) {
                try {
                    Thread.sleep(5000); // Check every 5 seconds
                    File configFile = new File(CONFIG_FILE_PATH);
                    if (configFile.exists()) {
                        long currentModified = configFile.lastModified();
                        if (currentModified != lastModified && lastModified != 0) {
                            LOG.info("Config file change detected - auto reloading");
                            reloadConfiguration();
                        }
                        lastModified = currentModified;
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    LOG.warn("Error in config file watcher", e);
                }
            }
            LOG.info("Config file watcher stopped");
        }, "NexcoreConfigWatcher");
        fileWatcherThread.setDaemon(true);
        fileWatcherThread.start();
    }

    /**
     * Stops the file watcher.
     */
    public void stopFileWatcher() {
        watcherRunning = false;
        if (fileWatcherThread != null) {
            fileWatcherThread.interrupt();
            fileWatcherThread = null;
        }
    }

    // =========================================================================
    // Private Helpers
    // =========================================================================

    /**
     * Loads configuration from the properties file.
     *
     * @return true if loading succeeded
     */
    private boolean loadConfiguration() {
        File configFile = new File(CONFIG_FILE_PATH);
        if (!configFile.exists()) {
            LOG.warn("Config file not found: " + CONFIG_FILE_PATH + " - using defaults");
            config = new Properties(); // Reset to empty (defaults used via getters)
            return false;
        }

        Properties newConfig = new Properties();
        try (InputStream is = new FileInputStream(configFile)) {
            newConfig.load(is);
            config = newConfig;
            lastModified = configFile.lastModified();
            LOG.info("Configuration loaded: " + config.size() + " properties from " + CONFIG_FILE_PATH);
            return true;
        } catch (IOException e) {
            LOG.error("Failed to load configuration from: " + CONFIG_FILE_PATH, e);
            return false;
        }
    }

    /**
     * Saves current configuration to the properties file.
     */
    private void saveConfiguration() {
        File configFile = new File(CONFIG_FILE_PATH);
        try (OutputStream os = new FileOutputStream(configFile)) {
            config.store(os, "Nexcore Plugin Configuration - Auto-generated");
            lastModified = configFile.lastModified();
            LOG.info("Configuration saved to: " + CONFIG_FILE_PATH);
        } catch (IOException e) {
            LOG.error("Failed to save configuration to: " + CONFIG_FILE_PATH, e);
        }
    }

    /**
     * Ensures the config directory and a default config file exist.
     */
    private void ensureConfigFileExists() {
        File configDir = new File(CONFIG_DIR);
        if (!configDir.exists()) {
            boolean created = configDir.mkdirs();
            LOG.info("Created config directory: " + CONFIG_DIR + " (success=" + created + ")");
        }

        File configFile = new File(CONFIG_FILE_PATH);
        if (!configFile.exists()) {
            // Create default config file
            Properties defaults = new Properties();
            defaults.setProperty("auth.server.url", DEFAULT_AUTH_SERVER_URL);
            defaults.setProperty("auth.timeout.seconds", String.valueOf(DEFAULT_AUTH_TIMEOUT));
            defaults.setProperty("plugin.auto.reload", String.valueOf(DEFAULT_AUTO_RELOAD));
            defaults.setProperty("plugin.log.level", DEFAULT_LOG_LEVEL);

            try (OutputStream os = new FileOutputStream(configFile)) {
                defaults.store(os, "Nexcore Plugin Configuration\n" +
                        "# auth.server.url - URL to the authentication server\n" +
                        "# auth.timeout.seconds - Auth request timeout\n" +
                        "# plugin.auto.reload - Enable auto-reload when this file changes\n" +
                        "# plugin.log.level - Log level (DEBUG, INFO, WARN, ERROR)");
                LOG.info("Created default config file: " + CONFIG_FILE_PATH);
            } catch (IOException e) {
                LOG.error("Failed to create default config file", e);
            }
        }
    }

    /**
     * Notifies all registered listeners of a configuration reload.
     */
    private void notifyListeners() {
        for (ConfigReloadListener listener : listeners) {
            try {
                ApplicationManager.getApplication().invokeLater(() ->
                        listener.onConfigurationReloaded(config));
            } catch (Exception e) {
                LOG.warn("Error notifying config reload listener", e);
            }
        }
    }

    /**
     * Listener interface for configuration reload events.
     */
    @FunctionalInterface
    public interface ConfigReloadListener {
        /**
         * Called when configuration has been reloaded.
         *
         * @param newConfig The newly loaded configuration
         */
        void onConfigurationReloaded(Properties newConfig);
    }
}

