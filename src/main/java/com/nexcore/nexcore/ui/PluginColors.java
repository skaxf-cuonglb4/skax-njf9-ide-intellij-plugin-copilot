package com.nexcore.nexcore.ui;

import com.intellij.ui.JBColor;

import java.awt.*;

/**
 * Centralized theme-aware color palette for the plugin.
 *
 * <h2>Why we use JBColor:</h2>
 * <p>
 * {@link JBColor} accepts two {@link Color} values: one for <b>Light Mode</b>
 * and one for <b>Dark Mode</b>. IntelliJ automatically picks the correct one
 * based on the current IDE theme. This means no manual theme-detection is needed.
 * </p>
 *
 * <h2>How to use:</h2>
 * <pre>
 *   // Instead of:
 *   label.setForeground(new Color(200, 200, 200));   // ← only works in dark mode
 *
 *   // Use:
 *   label.setForeground(PluginColors.TEXT_PRIMARY);  // ← adapts to both themes
 * </pre>
 *
 * <h2>How to add new colors:</h2>
 * <p>
 *   Add a new {@code public static final JBColor} constant below.
 *   First argument = light mode color, second = dark mode color.
 * </p>
 *
 * <h2>Color Groups:</h2>
 * <ul>
 *   <li><b>BACKGROUND_*</b>: Panel/container backgrounds</li>
 *   <li><b>TEXT_*</b>: Labels and text foregrounds</li>
 *   <li><b>FIELD_*</b>: Input field styling</li>
 *   <li><b>BUTTON_*</b>: Button backgrounds and foregrounds</li>
 *   <li><b>DIAGRAM_*</b>: Colors used in the class diagram view</li>
 *   <li><b>STATUS_*</b>: Feedback/status indicators</li>
 * </ul>
 *
 * @author Your Team
 * @version 1.0
 * @since 1.0
 */
public final class PluginColors {

    /** Static utility class – cannot be instantiated */
    private PluginColors() {}

    // =====================================================================
    // BACKGROUND COLORS
    // =====================================================================

    /**
     * Main panel background.
     * Light: Very light gray | Dark: IntelliJ's standard dark panel color
     */
    public static final JBColor BACKGROUND_MAIN = new JBColor(
        new Color(248, 249, 250),   // Light mode: nearly white
        new Color(43, 43, 43)       // Dark mode: IntelliJ dark panel
    );

    /**
     * Secondary/form area background.
     * Light: White | Dark: Slightly lighter than main
     */
    public static final JBColor BACKGROUND_FORM = new JBColor(
        Color.WHITE,
        new Color(60, 63, 65)       // Dark mode: IntelliJ editor dark
    );

    /**
     * Header/top bar background.
     * Light: Light gray | Dark: Dark panel header
     */
    public static final JBColor BACKGROUND_HEADER = new JBColor(
        new Color(250, 250, 250),
        new Color(60, 63, 65)
    );

    // =====================================================================
    // TEXT / FOREGROUND COLORS
    // =====================================================================

    /**
     * Primary text – main readable content.
     * Light: Near-black | Dark: Near-white
     */
    public static final JBColor TEXT_PRIMARY = new JBColor(
        new Color(30, 30, 30),      // Light mode: dark text
        new Color(200, 200, 200)    // Dark mode: light text
    );

    /**
     * Secondary text – labels, hints, supporting info.
     * Light: Medium gray | Dark: Lighter gray
     */
    public static final JBColor TEXT_SECONDARY = new JBColor(
        new Color(100, 100, 100),   // Light mode: medium gray
        new Color(158, 158, 158)    // Dark mode: lighter gray
    );

    /**
     * Muted text – version numbers, disabled info.
     * Light: Light gray | Dark: Dim gray
     */
    public static final JBColor TEXT_MUTED = new JBColor(
        new Color(160, 160, 160),
        new Color(100, 100, 100)
    );

    /**
     * Quaternary text – very subtle info.
     * Light: Very light gray | Dark: Very dim gray
     */
    public static final JBColor TEXT_QUATERNARY = new JBColor(
        new Color(200, 200, 200),
        new Color(80, 80, 80)
    );

    /**
     * Error/status text color (stays red in both themes).
     */
    public static final JBColor TEXT_ERROR = new JBColor(
        new Color(198, 40, 40),     // Light mode: darker red (readable on white)
        new Color(244, 67, 54)      // Dark mode: brighter red (readable on dark)
    );

    // =====================================================================
    // INPUT FIELD COLORS
    // =====================================================================

    /**
     * Input field background.
     * Light: White | Dark: Slightly lighter than panel
     */
    public static final JBColor FIELD_BACKGROUND = new JBColor(
        Color.WHITE,
        new Color(69, 73, 74)       // Dark mode: IntelliJ text field dark
    );

    /**
     * Input field foreground (typed text).
     */
    public static final JBColor FIELD_FOREGROUND = new JBColor(
        new Color(30, 30, 30),
        new Color(187, 187, 187)
    );

    /**
     * Input field border.
     * Light: Light gray border | Dark: Darker border
     */
    public static final JBColor FIELD_BORDER = new JBColor(
        new Color(180, 180, 180),
        new Color(97, 99, 101)
    );

    // =====================================================================
    // BUTTON COLORS
    // =====================================================================

    /**
     * Primary action button background (Login / Start).
     * Blue – same in both themes for brand consistency.
     */
    public static final JBColor BUTTON_PRIMARY_BG = new JBColor(
        new Color(25, 118, 210),    // Light: slightly darker blue for contrast on white
        new Color(33, 150, 243)     // Dark: standard blue
    );

    /**
     * Primary action button text. Always white for contrast.
     */
    public static final JBColor BUTTON_PRIMARY_FG = new JBColor(
        Color.WHITE,
        Color.WHITE
    );

    /**
     * Secondary/cancel button background.
     * Light: Light gray | Dark: Dim dark gray
     */
    public static final JBColor BUTTON_SECONDARY_BG = new JBColor(
        new Color(224, 224, 224),
        new Color(70, 70, 70)
    );

    /**
     * Secondary/cancel button text.
     */
    public static final JBColor BUTTON_SECONDARY_FG = new JBColor(
        new Color(50, 50, 50),
        new Color(200, 200, 200)
    );

    /**
     * Danger/exit button background.
     * Light: Subtle red tint | Dark: Dark red
     */
    public static final JBColor BUTTON_DANGER_BG = new JBColor(
        new Color(255, 235, 235),
        new Color(80, 40, 40)
    );

    /**
     * Danger/exit button text/border.
     */
    public static final JBColor BUTTON_DANGER_FG = new JBColor(
        new Color(198, 40, 40),
        new Color(244, 67, 54)
    );

    // =====================================================================
    // DIAGRAM COLORS  (used in ClassDiagramPanel)
    // =====================================================================

    // These diagram colors are intentionally vivid and consistent in both
    // themes (they are drawn on a canvas, not a system component background).
    // They use JBColor with slightly adjusted versions for light themes.

    /** Diagram canvas background */
    public static final JBColor DIAGRAM_BACKGROUND = new JBColor(
        new Color(250, 250, 255),   // Light: very light blue-white
        new Color(40, 44, 52)       // Dark: dark editor
    );

    /** Tooltip/hover background in diagram */
    public static final JBColor DIAGRAM_TOOLTIP_BG = new JBColor(
        new Color(255, 255, 220),   // Light: light yellow
        new Color(80, 80, 60)       // Dark: dark yellow-ish
    );

    /** Tooltip/hover text in diagram */
    public static final JBColor DIAGRAM_TOOLTIP_FG = new JBColor(
        new Color(30, 30, 30),
        new Color(230, 230, 200)
    );

    /** Class box background in diagram */
    public static final JBColor DIAGRAM_CLASS_BOX_BG = new JBColor(
        new Color(220, 235, 255),   // Light: light blue
        new Color(200, 210, 255)    // Dark: slightly brighter (same used today)
    );

    /** Class box border in diagram */
    public static final JBColor DIAGRAM_CLASS_BOX_BORDER = new JBColor(
        new Color(80, 110, 180),
        new Color(100, 120, 200)
    );

    /** Class box header background */
    public static final JBColor DIAGRAM_CLASS_BOX_HEADER = new JBColor(
        new Color(100, 130, 210),
        new Color(100, 120, 200)
    );

    /** Lifeline / vertical line in diagram */
    public static final JBColor DIAGRAM_LIFELINE = new JBColor(
        new Color(150, 160, 190),
        new Color(180, 180, 180)
    );

    /** Arrow / call arrow in diagram */
    public static final JBColor DIAGRAM_ARROW = new JBColor(
        new Color(100, 80, 170),    // Purple arrow, readable on light
        new Color(142, 124, 195)    // Purple arrow (original dark)
    );

    /** Arrow label text in diagram */
    public static final JBColor DIAGRAM_ARROW_LABEL = new JBColor(
        new Color(50, 40, 120),
        new Color(230, 230, 250)
    );

    // Component block colors (same hue, slightly desaturated for light theme)

    /** METHOD component fill */
    public static final Color DIAGRAM_METHOD     = new Color(66, 133, 244);

    /** TRY-CATCH component fill */
    public static final Color DIAGRAM_TRY_CATCH  = new Color(251, 188, 4);

    /** IF/ELSE component fill */
    public static final Color DIAGRAM_IF         = new Color(52, 168, 83);

    /** LOOP component fill */
    public static final Color DIAGRAM_LOOP       = new Color(234, 67, 53);

    /** SQL component fill */
    public static final Color DIAGRAM_SQL        = new Color(255, 138, 0);

    /** API/ELSE component fill */
    public static final Color DIAGRAM_API        = new Color(100, 180, 100);

    /** External call component fill */
    public static final Color DIAGRAM_EXTERNAL   = new Color(100, 100, 200);

    // =====================================================================
    // STATUS COLORS
    // =====================================================================

    /**
     * Success/positive indicator
     */
    public static final JBColor STATUS_SUCCESS = new JBColor(
        new Color(46, 125, 50),
        new Color(102, 187, 106)
    );

    /**
     * Warning indicator
     */
    public static final JBColor STATUS_WARNING = new JBColor(
        new Color(230, 120, 0),
        new Color(255, 167, 38)
    );

    /**
     * Error indicator
     */
    public static final JBColor STATUS_ERROR = new JBColor(
        new Color(198, 40, 40),
        new Color(244, 67, 54)
    );
}
