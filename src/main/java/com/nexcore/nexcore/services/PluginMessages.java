package com.nexcore.nexcore.services;

import com.intellij.DynamicBundle;
import com.intellij.openapi.util.SystemInfo;
import org.jetbrains.annotations.NonNls;
import org.jetbrains.annotations.PropertyKey;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * Internationalization (i18n) message provider for the plugin.
 *
 * <h2>How it works:</h2>
 * <p>
 * This class loads messages from property files in {@code resources/messages/}.
 * It automatically selects the correct language based on the IntelliJ IDE locale setting.
 * If no matching locale file exists, it falls back to English (default).
 * </p>
 *
 * <h2>How to add a new language:</h2>
 * <ol>
 *   <li>Create {@code src/main/resources/messages/PluginBundle_<locale>.properties}</li>
 *   <li>Example: {@code PluginBundle_ja.properties} for Japanese</li>
 *   <li>Copy all keys from {@code PluginBundle.properties} and translate the values</li>
 *   <li>No code change needed – it's picked up automatically!</li>
 * </ol>
 *
 * <h2>Supported locales (property files):</h2>
 * <ul>
 *   <li>{@code PluginBundle.properties} – English (default fallback)</li>
 *   <li>{@code PluginBundle_en.properties} – English (explicit)</li>
 *   <li>{@code PluginBundle_vi.properties} – Vietnamese</li>
 *   <li>Add more as needed following the pattern above</li>
 * </ul>
 *
 * <h2>Usage:</h2>
 * <pre>
 *   // Simple key lookup
 *   String label = PluginMessages.get("login.button.login");
 *
 *   // With placeholders ({0}, {1}, ...)
 *   String msg = PluginMessages.get("error.classNotFound", className, fileName);
 * </pre>
 *
 * <h2>How IntelliJ locale is detected:</h2>
 * <p>
 * IntelliJ stores its UI language in the IDE settings. This class reads
 * {@code Locale.getDefault()} which IntelliJ sets to match the IDE language.
 * Users change the IDE language via: {@code Help → Edit Custom VM Options}
 * or through {@code Settings → Appearance & Behavior → Appearance → Language}.
 * </p>
 *
 * @author Your Team
 * @version 1.0
 * @since 1.0
 */
public class PluginMessages {

    /** The base name for resource bundle files (maps to PluginBundle*.properties in resources/messages/) */
    @NonNls
    private static final String BUNDLE_PATH = "messages.PluginBundle";

    /**
     * Cached resource bundle – loaded once on first access.
     * Volatile ensures thread-safe lazy initialization.
     */
    private static volatile ResourceBundle bundle;

    /** Private constructor – this is a static utility class, not instantiatable */
    private PluginMessages() {}

    /**
     * Returns the localized string for the given key.
     * <p>
     * The locale is determined automatically from {@code Locale.getDefault()},
     * which IntelliJ sets to match the IDE's current language setting.
     * </p>
     *
     * <p><b>Fallback chain:</b></p>
     * <ol>
     *   <li>Try {@code PluginBundle_<language>_<country>.properties} (e.g., {@code _zh_CN})</li>
     *   <li>Try {@code PluginBundle_<language>.properties} (e.g., {@code _zh})</li>
     *   <li>Fall back to {@code PluginBundle.properties} (English)</li>
     *   <li>If all fail, return the key itself so nothing breaks</li>
     * </ol>
     *
     * @param key The message key (e.g., {@code "login.button.login"})
     * @return The localized string, or the key itself if not found
     */
    public static String get(String key) {
        try {
            return getBundle().getString(key);
        } catch (MissingResourceException e) {
            // Return key as fallback so the UI doesn't crash
            return key;
        }
    }

    /**
     * Returns a localized string with placeholders replaced by arguments.
     * <p>
     * Uses {@link MessageFormat} syntax: {@code {0}}, {@code {1}}, etc.
     * </p>
     *
     * <p>Example property file entry:</p>
     * <pre>
     *   error.classNotFound=Could not find class: {0} in file: {1}
     * </pre>
     *
     * <p>Usage:</p>
     * <pre>
     *   PluginMessages.get("error.classNotFound", "MyClass", "MyFile.java")
     *   // → "Could not find class: MyClass in file: MyFile.java"
     * </pre>
     *
     * @param key  The message key
     * @param args The arguments to substitute into placeholders
     * @return The formatted localized string
     */
    public static String get(String key, Object... args) {
        try {
            String pattern = getBundle().getString(key);
            return MessageFormat.format(pattern, args);
        } catch (MissingResourceException e) {
            return key;
        }
    }

    /**
     * Returns the currently active locale (for debugging/display purposes).
     *
     * @return The active locale
     */
    public static Locale getActiveLocale() {
        return Locale.getDefault();
    }

    /**
     * Lazily loads and caches the resource bundle for the current locale.
     * <p>
     * Thread-safe via double-checked locking pattern with volatile field.
     * The bundle is loaded only once and reused for all subsequent calls.
     * </p>
     *
     * @return The loaded ResourceBundle
     */
    private static ResourceBundle getBundle() {
        if (bundle == null) {
            synchronized (PluginMessages.class) {
                if (bundle == null) {
                    bundle = loadBundle();
                }
            }
        }
        return bundle;
    }

    /**
     * Loads the resource bundle with proper locale and class loader.
     * <p>
     * Uses the plugin's own class loader to ensure the properties files
     * inside the plugin JAR are found correctly.
     * </p>
     *
     * @return The loaded ResourceBundle, or an empty bundle on failure
     */
    private static ResourceBundle loadBundle() {
        try {
            Locale locale = Locale.getDefault();
            return ResourceBundle.getBundle(
                BUNDLE_PATH,
                locale,
                PluginMessages.class.getClassLoader()
            );
        } catch (MissingResourceException e) {
            // Last resort: return an empty bundle (all lookups return the key)
            return new ResourceBundle() {
                @Override
                protected Object handleGetObject(String key) { return key; }
                @Override
                public java.util.Enumeration<String> getKeys() {
                    return java.util.Collections.emptyEnumeration();
                }
            };
        }
    }

    /**
     * Forces the bundle to reload (useful if locale changes at runtime).
     * <p>
     * Call this if you need to support runtime language switching.
     * Note: Existing UI panels will need to be recreated to reflect the change.
     * </p>
     */
    public static void reload() {
        synchronized (PluginMessages.class) {
            bundle = null;
        }
    }
}

