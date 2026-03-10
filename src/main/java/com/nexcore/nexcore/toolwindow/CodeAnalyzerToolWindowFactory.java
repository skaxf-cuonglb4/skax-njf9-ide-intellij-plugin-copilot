package com.nexcore.nexcore.toolwindow;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowFactory;
import com.intellij.ui.content.Content;
import com.intellij.ui.content.ContentFactory;

import javax.swing.*;

/**
 * Factory class for creating the Code Analyzer tool window.
 * <p>
 * This class is the entry point for the IntelliJ plugin system.
 * When IntelliJ starts (or when the user first opens the tool window),
 * this factory is invoked to create the tool window's content.
 * </p>
 *
 * <h2>Why we use this:</h2>
 * <ul>
 *   <li>Plugin Integration: Required by IntelliJ to register custom tool windows</li>
 *   <li>Factory Pattern: Decouples creation logic from the IntelliJ framework</li>
 *   <li>Lifecycle Management: IntelliJ calls this when appropriate</li>
 * </ul>
 *
 * <h2>How it works:</h2>
 * <pre>
 * 1. IntelliJ reads plugin.xml
 * 2. Finds &lt;toolWindow&gt; declaration with factoryClass
 * 3. When tool window is needed, creates instance of this class
 * 4. Calls createToolWindowContent()
 * 5. Displays the returned content in the tool window
 * </pre>
 *
 * <h2>Registration (plugin.xml):</h2>
 * <pre>
 * &lt;extensions defaultExtensionNs="com.intellij"&gt;
 *   &lt;toolWindow
 *     id="Nexcore"
 *     anchor="left"
 *     factoryClass="com.example.demo1.toolwindow.CodeAnalyzerToolWindowFactory"
 *     icon="/icons/_Logo_nexcore.png"/&gt;
 * &lt;/extensions&gt;
 * </pre>
 *
 * @author Your Team
 * @version 1.0
 * @since 1.0
 */
public class CodeAnalyzerToolWindowFactory implements ToolWindowFactory {

    /**
     * Creates the content for the tool window.
     * <p>
     * This method is called by IntelliJ when the tool window needs to be displayed.
     * It:
     * <ol>
     *   <li>Creates the main content controller (CodeAnalyzerToolWindowContent)</li>
     *   <li>Gets the content panel from the controller</li>
     *   <li>Wraps it in IntelliJ's Content object</li>
     *   <li>Adds it to the tool window's content manager</li>
     * </ol>
     * </p>
     *
     * <h3>Threading:</h3>
     * <p>
     * This method is called on the UI thread (Event Dispatch Thread).
     * All UI construction happens synchronously.
     * </p>
     *
     * @param project The current IntelliJ Project
     * @param toolWindow The ToolWindow to populate with content
     */
    @Override
    public void createToolWindowContent(Project project, ToolWindow toolWindow) {
        // Create the main content controller
        CodeAnalyzerToolWindowContent content = new CodeAnalyzerToolWindowContent(project);

        // Get the content panel
        JPanel contentPanel = content.getContent();

        // Wrap in IntelliJ's Content object
        // Parameters:
        //   1. contentPanel - The actual UI component
        //   2. "" - Display name (empty means use tool window title)
        //   3. false - Not closeable (tool window itself is closeable)
        Content toolWindowContent = ContentFactory.getInstance().createContent(
                contentPanel,
                "",
                false
        );

        // Add to the tool window
        toolWindow.getContentManager().addContent(toolWindowContent);
    }

    /**
     * Determines if the tool window should be available for the given project.
     * <p>
     * This method is called before creating the tool window to check
     * if it should be shown for this project.
     * </p>
     *
     * <h3>Current Implementation:</h3>
     * <p>
     * Always returns true, making the tool window available for all projects.
     * You could customize this to, for example:
     * <ul>
     *   <li>Only show for Java projects</li>
     *   <li>Only show for projects with specific configuration</li>
     *   <li>Hide for certain project types</li>
     * </ul>
     * </p>
     *
     * @param project The project to check
     * @return true if the tool window should be available, false to hide it
     */
    @Override
    public boolean shouldBeAvailable(Project project) {
        return true;
    }
}

