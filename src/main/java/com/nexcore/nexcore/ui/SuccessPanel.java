package com.nexcore.nexcore.ui;

import com.intellij.openapi.util.IconLoader;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBPanel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Success screen panel displayed after successful authentication.
 * Shows NEXCORE branding with a success checkmark and start button.
 */
public class SuccessPanel extends JBPanel<SuccessPanel> {

    private final JButton startButton;
    private final Runnable onStart;

    /**
     * Creates a new SuccessPanel.
     *
     * @param onStart Callback to invoke when user clicks "Start Using Extension"
     */
    public SuccessPanel(Runnable onStart) {
        super(new BorderLayout());
        this.onStart = onStart;
        this.startButton = new JButton("Start Using Extension");
        setupUI();
    }

    private void setupUI() {
        setBackground(new Color(43, 43, 43)); // Dark background
        setBorder(new EmptyBorder(20, 40, 20, 40));

        // Main container
        JBPanel<JBPanel<?>> mainPanel = new JBPanel<>(new BorderLayout());
        mainPanel.setOpaque(false);

        // Top section - Logo and tagline
        JBPanel<JBPanel<?>> logoPanel = new JBPanel<>(new BorderLayout());
        logoPanel.setOpaque(false);
        logoPanel.setBorder(new EmptyBorder(0, 0, 50, 0));

        // Logo image
        Icon logoIcon = IconLoader.getIcon("/icons/_Logo.png", SuccessPanel.class);
        JBLabel logoLabel = new JBLabel(logoIcon);
        logoLabel.setHorizontalAlignment(SwingConstants.CENTER);

        // Tagline
        JBLabel taglineLabel = new JBLabel("Business value creator at your side");
        taglineLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        taglineLabel.setForeground(new Color(158, 158, 158)); // Gray
        taglineLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JBPanel<JBPanel<?>> logoContainer = new JBPanel<>(new BorderLayout(0, 5));
        logoContainer.setOpaque(false);
        logoContainer.add(logoLabel, BorderLayout.CENTER);
        logoContainer.add(taglineLabel, BorderLayout.SOUTH);
        logoPanel.add(logoContainer, BorderLayout.CENTER);

        // Center section - Success checkmark and text
        JBPanel<JBPanel<?>> centerPanel = new JBPanel<>(new GridBagLayout());
        centerPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.insets = new Insets(10, 0, 10, 0);

        // Success checkmark icon
        gbc.gridy = 0;
        JBLabel checkmarkLabel = createCheckmarkLabel();
        centerPanel.add(checkmarkLabel, gbc);

        // "Success!" text
        gbc.gridy = 1;
        gbc.insets = new Insets(20, 0, 10, 0);
        JBLabel successText = new JBLabel("Success!");
        successText.setFont(new Font("Arial", Font.PLAIN, 20));
        successText.setForeground(new Color(200, 200, 200));
        centerPanel.add(successText, gbc);

        // Start button
        gbc.gridy = 2;
        gbc.insets = new Insets(40, 0, 0, 0);
        startButton.setPreferredSize(new Dimension(250, 40));
        styleStartButton(startButton);
        startButton.addActionListener(e -> {
            if (onStart != null) {
                onStart.run();
            }
        });
        centerPanel.add(startButton, gbc);

        // Add panels to main panel
        mainPanel.add(logoPanel, BorderLayout.NORTH);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        add(mainPanel, BorderLayout.CENTER);
    }

    /**
     * Creates a success checkmark label with icon
     */
    private JBLabel createCheckmarkLabel() {
        // Load the check-circle-broken icon
        Icon checkIcon = IconLoader.getIcon("/icons/check-circle-broken.svg", SuccessPanel.class);
        JBLabel checkmarkLabel = new JBLabel(checkIcon);
        checkmarkLabel.setHorizontalAlignment(SwingConstants.CENTER);

        return checkmarkLabel;
    }

    /**
     * Styles the start button with blue background
     */
    private void styleStartButton(JButton button) {
        button.setBackground(new Color(33, 150, 243)); // Blue
        button.setForeground(Color.WHITE);
        button.setFont(new Font("Arial", Font.BOLD, 13));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
    }
}

