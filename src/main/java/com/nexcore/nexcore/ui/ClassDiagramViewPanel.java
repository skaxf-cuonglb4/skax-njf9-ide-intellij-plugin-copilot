package com.nexcore.nexcore.ui;

import com.nexcore.nexcore.model.ClassDiagramData;
import com.intellij.openapi.project.Project;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.JBPanel;

import javax.swing.*;
import java.awt.*;

/**
 * Container panel for class diagram view with back button and title.
 *
 * @author Your Team
 * @version 1.0
 * @since 1.0
 */
@SuppressWarnings("UseJBColor")
public class ClassDiagramViewPanel extends JBPanel<ClassDiagramViewPanel> {

    private final Project project;
    private final ClassDiagramData diagramData;
    private final Runnable backCallback;

    /**
     * Creates a new ClassDiagramViewPanel.
     *
     * @param project The IntelliJ project
     * @param diagramData The class diagram data
     * @param backCallback Callback for back button
     */
    public ClassDiagramViewPanel(Project project, ClassDiagramData diagramData, Runnable backCallback) {
        super(new BorderLayout());
        this.project = project;
        this.diagramData = diagramData;
        this.backCallback = backCallback;

        // Make this panel focusable so IntelliJ can focus the editor
        setFocusable(true);

        setupUI();
    }

    /**
     * Sets up the user interface.
     */
    private void setupUI() {
        // Top panel with back button and title
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(new JBColor(new Color(250, 250, 250), new Color(60, 63, 65)));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Back button
        JButton backButton = new JButton("← Back to Code Tree");
        backButton.setFocusPainted(false);
        backButton.addActionListener(e -> {
            if (backCallback != null) {
                backCallback.run();
            }
        });
        topPanel.add(backButton, BorderLayout.WEST);

        // Title
        JLabel titleLabel = new JLabel("Class Diagram: " + diagramData.getClassName());
        titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);
        topPanel.add(titleLabel, BorderLayout.CENTER);

        // Legend panel
        JPanel legendPanel = createLegendPanel();
        topPanel.add(legendPanel, BorderLayout.EAST);

        add(topPanel, BorderLayout.NORTH);

        // Class diagram panel - UML sequence style with nested components
        ClassDiagramPanel diagramPanel = new ClassDiagramPanel(project, diagramData);
        add(diagramPanel, BorderLayout.CENTER);
    }

    /**
     * Creates the legend panel.
     */
    private JPanel createLegendPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        panel.setOpaque(false);

        addLegendItem(panel, "Method", new Color(66, 133, 244));
        addLegendItem(panel, "Try-Catch", new Color(251, 188, 4));
        addLegendItem(panel, "If/Else", new Color(52, 168, 83));
        addLegendItem(panel, "Loop", new Color(234, 67, 53));
        addLegendItem(panel, "SQL", new Color(255, 138, 0));
        addLegendItem(panel, "API", new Color(233, 30, 99));

        return panel;
    }

    /**
     * Adds a legend item.
     */
    private void addLegendItem(JPanel panel, String text, Color color) {
        JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, 3, 0));
        item.setOpaque(false);

        JLabel colorBox = new JLabel("  ");
        colorBox.setOpaque(true);
        colorBox.setBackground(color);
        colorBox.setBorder(BorderFactory.createLineBorder(Color.GRAY));

        JLabel label = new JLabel(text);
        label.setFont(new Font("Arial", Font.PLAIN, 11));

        item.add(colorBox);
        item.add(label);
        panel.add(item);
    }
}
