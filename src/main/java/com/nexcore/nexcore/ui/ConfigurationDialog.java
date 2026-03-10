package com.nexcore.nexcore.ui;

import com.nexcore.nexcore.services.PluginConfigurationService;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.openapi.ui.Messages;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBTextField;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.util.Properties;

/**
 * Configuration dialog for the Nexcore plugin (F05).
 * <p>
 * Provides a UI for viewing and editing plugin configuration, and
 * a "Reload Configuration" button to hot-reload settings without restart.
 * </p>
 *
 * <h2>Features:</h2>
 * <ul>
 *   <li>View current configuration values</li>
 *   <li>Edit authentication server URL and timeout</li>
 *   <li>Enable/disable config auto-reload (file watching)</li>
 *   <li>Manually trigger configuration reload</li>
 *   <li>View config file location</li>
 * </ul>
 *
 * @author Nexcore Team
 * @version 1.0
 * @since 1.0
 */
public class ConfigurationDialog extends DialogWrapper {

    private final Project project;
    private final PluginConfigurationService configService;

    // Form fields
    private JBTextField authServerUrlField;
    private JBTextField authTimeoutField;
    private JCheckBox autoReloadCheckbox;
    private JComboBox<String> logLevelCombo;
    private JBLabel statusLabel;
    private JBLabel configFilePathLabel;

    /**
     * Creates the Configuration dialog.
     *
     * @param project The current IntelliJ project
     */
    public ConfigurationDialog(Project project) {
        super(project, true);
        this.project = project;
        this.configService = PluginConfigurationService.getInstance();
        setTitle("Nexcore Configuration");
        setOKButtonText("Save");
        setCancelButtonText("Close");
        init();
    }

    @Override
    protected JComponent createCenterPanel() {
        JPanel mainPanel = new JPanel(new BorderLayout(0, 15));
        mainPanel.setPreferredSize(new Dimension(520, 400));
        mainPanel.setBorder(new EmptyBorder(10, 15, 10, 15));

        // =====================================================================
        // Authentication Settings Section
        // =====================================================================
        JPanel authPanel = new JPanel(new GridBagLayout());
        authPanel.setBorder(new TitledBorder("Authentication Settings"));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 8, 5, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Auth Server URL
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.3;
        authPanel.add(new JBLabel("Server URL:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.7;
        authServerUrlField = new JBTextField(configService.getAuthServerUrl());
        authPanel.add(authServerUrlField, gbc);

        // Auth Timeout
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.3;
        authPanel.add(new JBLabel("Timeout (seconds):"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.7;
        authTimeoutField = new JBTextField(String.valueOf(configService.getAuthTimeoutSeconds()));
        authPanel.add(authTimeoutField, gbc);

        // =====================================================================
        // Plugin Settings Section
        // =====================================================================
        JPanel pluginPanel = new JPanel(new GridBagLayout());
        pluginPanel.setBorder(new TitledBorder("Plugin Settings"));

        gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 8, 5, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Log Level
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.3;
        pluginPanel.add(new JBLabel("Log Level:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.7;
        logLevelCombo = new JComboBox<>(new String[]{"DEBUG", "INFO", "WARN", "ERROR"});
        logLevelCombo.setSelectedItem(configService.getLogLevel());
        pluginPanel.add(logLevelCombo, gbc);

        // Auto Reload
        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 2;
        autoReloadCheckbox = new JCheckBox("Auto-reload configuration when file changes");
        autoReloadCheckbox.setSelected(configService.isAutoReloadEnabled());
        pluginPanel.add(autoReloadCheckbox, gbc);

        // =====================================================================
        // Reload Section
        // =====================================================================
        JPanel reloadPanel = new JPanel(new BorderLayout(10, 5));
        reloadPanel.setBorder(new TitledBorder("Reload Configuration"));

        JPanel reloadButtonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton reloadButton = new JButton("🔄  Reload Now");
        reloadButton.setFont(new Font("Arial", Font.BOLD, 12));
        reloadButton.setToolTipText("Reload configuration from file without restarting");
        reloadButton.addActionListener(e -> handleReloadConfiguration(reloadButton));
        reloadButtonPanel.add(reloadButton);

        JButton openFileButton = new JButton("Open Config File");
        openFileButton.addActionListener(e -> openConfigFile());
        reloadButtonPanel.add(openFileButton);

        reloadPanel.add(reloadButtonPanel, BorderLayout.NORTH);

        // Config file path label
        configFilePathLabel = new JBLabel("<html><small>Config file: "
                + configService.getConfigFilePath() + "</small></html>");
        configFilePathLabel.setForeground(Color.GRAY);
        reloadPanel.add(configFilePathLabel, BorderLayout.CENTER);

        // Status label
        statusLabel = new JBLabel("");
        statusLabel.setForeground(new Color(50, 150, 50));
        reloadPanel.add(statusLabel, BorderLayout.SOUTH);

        // =====================================================================
        // Assemble main panel
        // =====================================================================
        JPanel topPanel = new JPanel(new GridLayout(2, 1, 0, 10));
        topPanel.add(authPanel);
        topPanel.add(pluginPanel);

        mainPanel.add(topPanel, BorderLayout.CENTER);
        mainPanel.add(reloadPanel, BorderLayout.SOUTH);

        return mainPanel;
    }

    @Override
    protected void doOKAction() {
        // Validate and save
        String url = authServerUrlField.getText().trim();
        String timeoutStr = authTimeoutField.getText().trim();

        if (url.isEmpty()) {
            Messages.showErrorDialog(project, "Server URL cannot be empty.", "Validation Error");
            return;
        }

        try {
            int timeout = Integer.parseInt(timeoutStr);
            if (timeout <= 0 || timeout > 300) {
                Messages.showErrorDialog(project,
                        "Timeout must be between 1 and 300 seconds.", "Validation Error");
                return;
            }
        } catch (NumberFormatException e) {
            Messages.showErrorDialog(project, "Timeout must be a valid number.", "Validation Error");
            return;
        }

        // Save settings
        PluginConfigurationService svc = PluginConfigurationService.getInstance();
        svc.setProperty("auth.server.url", url);
        svc.setProperty("auth.timeout.seconds", timeoutStr);
        svc.setProperty("plugin.log.level", (String) logLevelCombo.getSelectedItem());
        svc.setProperty("plugin.auto.reload", String.valueOf(autoReloadCheckbox.isSelected()));

        // Start/stop file watcher based on setting
        if (autoReloadCheckbox.isSelected()) {
            svc.startFileWatcher();
        } else {
            svc.stopFileWatcher();
        }

        Messages.showInfoMessage(project, "Configuration saved successfully!", "Configuration Saved");
        super.doOKAction();
    }

    /**
     * Handles the "Reload Now" button click.
     */
    private void handleReloadConfiguration(JButton reloadButton) {
        reloadButton.setEnabled(false);
        statusLabel.setForeground(Color.GRAY);
        statusLabel.setText("Reloading...");

        // Reload on background thread
        new Thread(() -> {
            boolean success = PluginConfigurationService.getInstance().reloadConfiguration();
            SwingUtilities.invokeLater(() -> {
                if (success) {
                    // Refresh form fields with new values
                    PluginConfigurationService svc = PluginConfigurationService.getInstance();
                    authServerUrlField.setText(svc.getAuthServerUrl());
                    authTimeoutField.setText(String.valueOf(svc.getAuthTimeoutSeconds()));
                    logLevelCombo.setSelectedItem(svc.getLogLevel());
                    autoReloadCheckbox.setSelected(svc.isAutoReloadEnabled());

                    statusLabel.setForeground(new Color(50, 150, 50));
                    statusLabel.setText("✓ Configuration reloaded successfully at " +
                            new java.util.Date().toString().substring(11, 19));
                } else {
                    statusLabel.setForeground(new Color(200, 50, 50));
                    statusLabel.setText("✗ Reload failed - check log for details");
                }
                reloadButton.setEnabled(true);
            });
        }, "NexcoreReloadConfig").start();
    }

    /**
     * Opens the config file in the system's default text editor.
     */
    private void openConfigFile() {
        try {
            java.io.File configFile = new java.io.File(configService.getConfigFilePath());
            if (configFile.exists()) {
                Desktop.getDesktop().open(configFile);
            } else {
                Messages.showWarningDialog(project,
                        "Config file not found:\n" + configService.getConfigFilePath(),
                        "File Not Found");
            }
        } catch (Exception e) {
            Messages.showErrorDialog(project,
                    "Could not open config file: " + e.getMessage(),
                    "Error");
        }
    }

    @Override
    protected String getDimensionServiceKey() {
        return "Nexcore.ConfigurationDialog";
    }
}

