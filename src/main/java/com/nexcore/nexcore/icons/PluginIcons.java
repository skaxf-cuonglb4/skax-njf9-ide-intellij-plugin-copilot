package com.nexcore.nexcore.icons;

import com.intellij.openapi.util.IconLoader;

import javax.swing.*;

/**
 * Central registry for all icons used in the Code Analyzer plugin.
 * <p>
 * This class provides a single location for managing plugin icons.
 * Icons are loaded lazily using IntelliJ's IconLoader for optimal performance.
 * </p>
 *
 * <h2>Why we use this:</h2>
 * <ul>
 *   <li>Centralization: All icons defined in one place</li>
 *   <li>Lazy Loading: Icons loaded only when first accessed</li>
 *   <li>Type Safety: Compile-time checking of icon references</li>
 *   <li>Maintainability: Easy to update icon paths</li>
 * </ul>
 *
 * <h2>How to use:</h2>
 * <pre>
 * // In plugin.xml or Java code
 * Icon icon = PluginIcons.TOOL_WINDOW;
 * </pre>
 *
 * <h2>Adding new icons:</h2>
 * <ol>
 *   <li>Add the icon file to src/main/resources/icons/</li>
 *   <li>Add a public static final field here</li>
 *   <li>Use IconLoader.getIcon() to load it</li>
 * </ol>
 *
 * @author Your Team
 * @version 1.0
 * @since 1.0
 */
public final class PluginIcons {

    /**
     * Icon for the tool window (shown in the IDE sidebar).
     * <p>
     * File: /icons/_Logo_nexcore.png<br>
     * Size: 13x13 pixels (standard tool window icon size)<br>
     * Format: SVG (scalable vector graphics)
     * </p>
     */
    public static final Icon TOOL_WINDOW = IconLoader.getIcon(
            "/icons/_Logo_nexcore.png",
            PluginIcons.class
    );

    /**
     * Private constructor to prevent instantiation.
     * <p>
     * This is a utility class with only static members,
     * so it should not be instantiated.
     * </p>
     */
    private PluginIcons() {
        throw new AssertionError("Utility class - do not instantiate");
    }
}

