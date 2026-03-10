package com.nexcore.nexcore.ui;

import com.nexcore.nexcore.services.AuthenticationService;
import com.nexcore.nexcore.services.AuthStateService;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.openapi.ui.Messages;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBPasswordField;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Dialog for changing the user's password (F04).
 * <p>
 * Displays a form with:
 * <ul>
 *   <li>Current password field</li>
 *   <li>New password field</li>
 *   <li>Confirm new password field</li>
 * </ul>
 * Validates password policy before submitting.
 * </p>
 *
 * <h2>Password Policy:</h2>
 * <ul>
 *   <li>Minimum 8 characters</li>
 *   <li>At least one uppercase letter</li>
 *   <li>At least one digit</li>
 *   <li>New password must match confirmation</li>
 *   <li>New password must differ from current password</li>
 * </ul>
 *
 * @author Nexcore Team
 * @version 1.0
 * @since 1.0
 */
public class ChangePasswordDialog extends DialogWrapper {

    private final Project project;
    private JBPasswordField currentPasswordField;
    private JBPasswordField newPasswordField;
    private JBPasswordField confirmPasswordField;
    private JBLabel statusLabel;
    private final ExecutorService executor;

    /**
     * Creates the Change Password dialog.
     *
     * @param project The current IntelliJ project
     */
    public ChangePasswordDialog(Project project) {
        super(project, true);
        this.project = project;
        this.executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "ChangePassword-Thread");
            t.setDaemon(true);
            return t;
        });
        setTitle("Change Password");
        setOKButtonText("Change Password");
        setCancelButtonText("Cancel");
        init();
    }

    @Override
    protected JComponent createCenterPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setPreferredSize(new Dimension(400, 280));
        panel.setBorder(new EmptyBorder(10, 20, 10, 20));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(6, 0, 6, 0);
        gbc.gridx = 0;
        gbc.weightx = 1.0;

        // Title
        gbc.gridy = 0;
        JBLabel titleLabel = new JBLabel("Change Your Password");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 14));
        panel.add(titleLabel, gbc);

        // Subtitle
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 15, 0);
        JBLabel subtitleLabel = new JBLabel("Logged in as: " + getUsername());
        subtitleLabel.setFont(new Font("Arial", Font.PLAIN, 11));
        subtitleLabel.setForeground(Color.GRAY);
        panel.add(subtitleLabel, gbc);

        gbc.insets = new Insets(5, 0, 3, 0);

        // Current Password
        gbc.gridy = 2;
        panel.add(new JBLabel("Current Password:"), gbc);
        gbc.gridy = 3;
        currentPasswordField = new JBPasswordField();
        currentPasswordField.setPreferredSize(new Dimension(360, 32));
        panel.add(currentPasswordField, gbc);

        // New Password
        gbc.gridy = 4;
        panel.add(new JBLabel("New Password:"), gbc);
        gbc.gridy = 5;
        newPasswordField = new JBPasswordField();
        newPasswordField.setPreferredSize(new Dimension(360, 32));
        panel.add(newPasswordField, gbc);

        // Confirm New Password
        gbc.gridy = 6;
        panel.add(new JBLabel("Confirm New Password:"), gbc);
        gbc.gridy = 7;
        confirmPasswordField = new JBPasswordField();
        confirmPasswordField.setPreferredSize(new Dimension(360, 32));
        panel.add(confirmPasswordField, gbc);

        // Password Policy hint
        gbc.gridy = 8;
        gbc.insets = new Insets(8, 0, 3, 0);
        JBLabel policyLabel = new JBLabel("<html><small>Policy: min 8 chars, 1 uppercase, 1 digit</small></html>");
        policyLabel.setForeground(Color.GRAY);
        panel.add(policyLabel, gbc);

        // Status Label
        gbc.gridy = 9;
        gbc.insets = new Insets(5, 0, 0, 0);
        statusLabel = new JBLabel("");
        statusLabel.setForeground(new Color(200, 50, 50));
        panel.add(statusLabel, gbc);

        return panel;
    }

    @Override
    protected void doOKAction() {
        String currentPassword = new String(currentPasswordField.getPassword());
        String newPassword = new String(newPasswordField.getPassword());
        String confirmPassword = new String(confirmPasswordField.getPassword());

        // Validate inputs
        String validationError = validateInputs(currentPassword, newPassword, confirmPassword);
        if (validationError != null) {
            statusLabel.setText(validationError);
            return;
        }

        // Disable OK button during processing
        getOKAction().setEnabled(false);
        statusLabel.setForeground(Color.GRAY);
        statusLabel.setText("Verifying current password...");

        // Perform change on background thread
        String username = getUsername();
        executor.submit(() -> {
            // Step 1: Verify current password
            AuthenticationService authService = new AuthenticationService();
            authService.authenticate(username, currentPassword, (success, message) -> {
                if (!success) {
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setForeground(new Color(200, 50, 50));
                        statusLabel.setText("Current password is incorrect.");
                        getOKAction().setEnabled(true);
                    });
                    return;
                }

                // Step 2: Submit change (simulated - replace with actual API)
                performPasswordChange(username, currentPassword, newPassword);
            });
        });
    }

    /**
     * Performs the actual password change API call.
     * Replace with real HTTP call in production.
     */
    private void performPasswordChange(String username, String currentPassword, String newPassword) {
        // TODO: Replace with actual HTTP API call to change password:
        // POST /api/auth/change-password
        // Body: { "username": "...", "currentPassword": "...", "newPassword": "..." }
        try {
            Thread.sleep(500); // Simulate API call

            // Simulated success
            SwingUtilities.invokeLater(() -> {
                Messages.showInfoMessage(
                        project,
                        "Password changed successfully!\nPlease use your new password on next login.",
                        "Password Changed"
                );
                close(OK_EXIT_CODE);
            });
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Validates the password change inputs against the password policy.
     *
     * @return An error message string if invalid, or null if valid
     */
    private String validateInputs(String currentPassword, String newPassword, String confirmPassword) {
        if (currentPassword.isEmpty()) {
            return "Please enter your current password.";
        }
        if (newPassword.isEmpty()) {
            return "Please enter a new password.";
        }
        if (confirmPassword.isEmpty()) {
            return "Please confirm your new password.";
        }
        if (!newPassword.equals(confirmPassword)) {
            return "New password and confirmation do not match.";
        }
        if (newPassword.length() < 8) {
            return "New password must be at least 8 characters.";
        }
        if (!newPassword.matches(".*[A-Z].*")) {
            return "New password must contain at least one uppercase letter.";
        }
        if (!newPassword.matches(".*[0-9].*")) {
            return "New password must contain at least one digit.";
        }
        if (newPassword.equals(currentPassword)) {
            return "New password must differ from current password.";
        }
        return null; // All valid
    }

    /**
     * Gets the currently authenticated username.
     */
    private String getUsername() {
        String username = AuthStateService.getInstance().getCurrentUsername();
        return username != null ? username : "Unknown";
    }

    @Override
    protected String getDimensionServiceKey() {
        return "Nexcore.ChangePasswordDialog";
    }
}

