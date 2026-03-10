package com.nexcore.nexcore.ui;

import com.intellij.openapi.util.IconLoader;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBPanel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.AffineTransform;

/**
 * Loading screen panel displayed during authentication.
 * Shows NEXCORE branding with a loading spinner.
 */
public class LoadingPanel extends JBPanel<LoadingPanel> {

    private final JButton cancelButton;
    private final Runnable onCancel;

    /**
     * Creates a new LoadingPanel.
     *
     * @param onCancel Callback to invoke when user clicks cancel
     */
    public LoadingPanel(Runnable onCancel) {
        super(new BorderLayout());
        this.onCancel = onCancel;
        this.cancelButton = new JButton("Cancel & Try Again");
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
        Icon logoIcon = IconLoader.getIcon("/icons/_Logo.png", LoadingPanel.class);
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

        // Center section - Loading animation and text
        JBPanel<JBPanel<?>> centerPanel = new JBPanel<>(new GridBagLayout());
        centerPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.insets = new Insets(10, 0, 10, 0);

        // Loading spinner (we'll use a simple animated label)
        gbc.gridy = 0;
        JComponent spinnerLabel = createSpinnerLabel();
        centerPanel.add(spinnerLabel, gbc);

        // "Logging In..." text
        gbc.gridy = 1;
        gbc.insets = new Insets(20, 0, 10, 0);
        JBLabel loadingText = new JBLabel("Logging In...");
        loadingText.setFont(new Font("Arial", Font.PLAIN, 16));
        loadingText.setForeground(new Color(200, 200, 200));
        centerPanel.add(loadingText, gbc);

        // Info text
        gbc.gridy = 2;
        gbc.insets = new Insets(30, 0, 10, 0);
        JBLabel infoLabel = new JBLabel("<html><center>This may take a bit longer the first time.<br>Please do not close the app.</center></html>");
        infoLabel.setFont(new Font("Arial", Font.PLAIN, 11));
        infoLabel.setForeground(new Color(158, 158, 158));
        infoLabel.setHorizontalAlignment(SwingConstants.CENTER);
        centerPanel.add(infoLabel, gbc);

        // Cancel button
        gbc.gridy = 3;
        gbc.insets = new Insets(30, 0, 0, 0);
        cancelButton.setPreferredSize(new Dimension(200, 35));
        styleCancelButton(cancelButton);
        cancelButton.addActionListener(e -> {
            if (onCancel != null) {
                onCancel.run();
            }
        });
        centerPanel.add(cancelButton, gbc);

        // Add panels to main panel
        mainPanel.add(logoPanel, BorderLayout.NORTH);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        add(mainPanel, BorderLayout.CENTER);
    }

    /**
     * Creates an animated loading spinner with rotating icon
     */
    private JComponent createSpinnerLabel() {
        // Load the loading icon (use Icon interface, not ImageIcon)
        Icon loadingIcon = IconLoader.getIcon("/icons/loading-icon.png", LoadingPanel.class);

        // Get icon dimensions
        final int iconWidth = loadingIcon.getIconWidth();
        final int iconHeight = loadingIcon.getIconHeight();

        // Create animated panel that rotates the icon
        JPanel animatedPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

                int width = getWidth();
                int height = getHeight();

                // Get current rotation angle
                Double angle = (Double) getClientProperty("angle");
                if (angle == null) angle = 0.0;

                // Rotate around center
                AffineTransform old = g2d.getTransform();
                g2d.translate(width / 2, height / 2);
                g2d.rotate(Math.toRadians(angle));
                g2d.translate(-iconWidth / 2, -iconHeight / 2);

                // Draw the icon
                loadingIcon.paintIcon(this, g2d, 0, 0);

                g2d.setTransform(old);
            }
        };

        animatedPanel.setOpaque(false);
        animatedPanel.setPreferredSize(new Dimension(Math.max(100, iconWidth), Math.max(100, iconHeight)));
        animatedPanel.putClientProperty("angle", 0.0);

        // Animate the rotation
        Timer rotationTimer = new Timer(16, e -> {
            Double currentAngle = (Double) animatedPanel.getClientProperty("angle");
            if (currentAngle == null) currentAngle = 0.0;
            currentAngle += 3; // Rotate 3 degrees per frame
            if (currentAngle >= 360) {
                currentAngle -= 360;
            }
            animatedPanel.putClientProperty("angle", currentAngle);
            animatedPanel.repaint();
        });
        rotationTimer.start();

        return animatedPanel;
    }

    /**
     * Styles the cancel button
     */
    private void styleCancelButton(JButton button) {
        button.setBackground(new Color(70, 70, 70));
        button.setForeground(new Color(200, 200, 200));
        button.setFont(new Font("Arial", Font.PLAIN, 12));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
    }
}

