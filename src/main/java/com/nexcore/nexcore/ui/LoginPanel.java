package com.nexcore.nexcore.ui;

import com.intellij.openapi.ui.ComboBox;
import com.intellij.ui.JBColor;
import com.nexcore.nexcore.callbacks.LoginCallback;
import com.nexcore.nexcore.services.CredentialStorageService;
import com.nexcore.nexcore.services.PluginMessages;
import com.intellij.openapi.util.IconLoader;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBPanel;
import com.intellij.ui.components.JBPasswordField;
import com.intellij.ui.components.JBTextField;
import com.intellij.ui.components.JBCheckBox;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * UI Panel for user authentication/login.
 * <p>
 * This panel displays a login form with username and password fields,
 * along with a login button. When the user submits their credentials,
 * it validates the input and triggers the login callback.
 * </p>
 *
 * <h2>Why we use this:</h2>
 * <ul>
 *   <li>User Authentication: Gateway to the plugin's functionality</li>
 *   <li>Input Validation: Client-side validation before server call</li>
 *   <li>User Feedback: Status messages inform user of authentication progress</li>
 *   <li>Decoupling: Uses callbacks to separate UI from business logic</li>
 * </ul>
 *
 * <h2>Design Pattern:</h2>
 * <p>
 * This implements the <strong>Observer Pattern</strong> via callbacks:
 * <ul>
 *   <li>LoginPanel is the Subject (generates login events)</li>
 *   <li>CodeAnalyzerToolWindowContent is the Observer (handles login events)</li>
 *   <li>LoginCallback is the interface connecting them</li>
 * </ul>
 * </p>
 *
 * <h2>Layout Structure:</h2>
 * <pre>
 * ┌─────────────────────────────────┐
 * │    Code Analyzer Login          │ (Title)
 * │                                 │
 * │ Username: [____________]        │ (Input field)
 * │ Password: [____________]        │ (Password field)
 * │                                 │
 * │      [  Login Button  ]         │ (Action button)
 * │                                 │
 * │   Authenticating...             │ (Status label - red)
 * │                                 │
 * │ Demo credentials: admin/admin   │ (Info label)
 * └─────────────────────────────────┘
 * </pre>
 *
 * @author Your Team
 * @version 1.0
 * @since 1.0
 */
public class LoginPanel extends JBPanel<LoginPanel> {

    // UI Components
    private final JBTextField usernameField;
    private final JBPasswordField passwordField;

    private final JLabel usernameError = new JLabel(" ");
    private final JLabel passwordError = new JLabel(" ");

    private GridBagConstraints usernameErrGbc;
    private GridBagConstraints passwordErrGbc;
    private JBPanel<JBPanel<?>> formPanel;
    private final JButton loginButton;
    private final JButton cancelButton;
    private final JButton exitButton;
    private final JBLabel statusLabel;
    private final JBCheckBox autoLoginCheckbox;
    private IconInputContainer userIdView;
    private IconInputContainer passwordView;
    private IconInputContainer domainView;
    private IconInputContainer ipView;
    private IconInputContainer portView;

    // Callback for login events
    private final LoginCallback loginCallback;

    // ====== constants ======
    private static final int DOMAIN_DEV_VDI = 1;
    private static final int DOMAIN_LOCAL_WIN = 2;
    private static final int DOMAIN_WSL = 3;
    private static final int DOMAIN_MANUAL = 4;

    private static final String IP_DEV_VDI = "10.250.8.38";
    private static final String IP_LOCAL_WIN = "127.0.0.1";
    private static final String IP_WSL = "::1";
    private static final String DEFAULT_PORT = "21610";

    // ====== fields ======
    private ComboBox<DomainOption> domainCombo;
    private com.intellij.ui.components.JBTextField ipField;
    private com.intellij.ui.components.JBTextField portField;


    // helper: clamp width/height
    private static void setFixedSize(JComponent c, int w, int h) {
        java.awt.Dimension d = new java.awt.Dimension(w, h);
        c.setPreferredSize(d);
        c.setMinimumSize(d);
        c.setMaximumSize(d);
    }

    // simple record for options
    private static final class DomainOption {
        final int id;
        final String text;

        DomainOption(int id, String text) {
            this.id = id;
            this.text = text;
        }

        @Override
        public String toString() {
            return text;
        } // fallback
    }


    // ====== behavior methods (business rules) ======
    private void applyDomainSelection() {
        DomainOption opt = (DomainOption) domainCombo.getSelectedItem();
        int id = (opt != null ? opt.id : DOMAIN_DEV_VDI);

        switch (id) {
            case DOMAIN_DEV_VDI -> lockIpAndPort(IP_DEV_VDI, DEFAULT_PORT);
            case DOMAIN_LOCAL_WIN -> lockIpAndPort(IP_LOCAL_WIN, DEFAULT_PORT);
            case DOMAIN_WSL -> lockIpAndPort(IP_WSL, DEFAULT_PORT);
            case DOMAIN_MANUAL -> unlockIpAndPort();
        }
    }

    private void lockIpAndPort(String ip, String port) {
        ipField.setText(ip);
        portField.setText(port);
        ipField.setEnabled(false);
        portField.setEnabled(false);
        if (ipView != null) ipView.setEnabled(false);   // lock visual too
        if (portView != null) portView.setEnabled(false);
    }

    private void unlockIpAndPort() {
        ipField.setEnabled(true);
        portField.setEnabled(true);
        if (ipView != null) ipView.setEnabled(true);
        if (portView != null) portView.setEnabled(true);
        // optional: clear values
        ipField.setText("");
        portField.setText("");
    }

    /**
     * Creates a new LoginPanel with the specified callback.
     *
     * @param loginCallback The callback to invoke when user submits login (must not be null)
     * @throws IllegalArgumentException if loginCallback is null
     */
    public LoginPanel(LoginCallback loginCallback) {
        super(new BorderLayout());

        if (loginCallback == null) {
            throw new IllegalArgumentException("LoginCallback cannot be null");
        }

        this.loginCallback = loginCallback;
        this.usernameField = new JBTextField();
        this.passwordField = new JBPasswordField();

        this.loginButton = new JButton(PluginMessages.get("login.button.login"));
        this.cancelButton = new JButton(PluginMessages.get("login.button.cancel"));
        this.exitButton = new JButton(PluginMessages.get("login.button.exit"));
        this.statusLabel = new JBLabel("");
        this.autoLoginCheckbox = new JBCheckBox("Auto Login");

        // Pre-fill from saved credentials if auto login is configured
        CredentialStorageService credStorage = CredentialStorageService.getInstance();
        if (credStorage.isAutoLoginEnabled()) {
            usernameField.setText(credStorage.getSavedUsername());
            passwordField.setText(credStorage.getSavedPassword());
            autoLoginCheckbox.setSelected(true);
        }

        setupUI();
    }

    /**
     * Sets up the user interface layout and components.
     * <p>
     * This method creates a form using GridBagLayout for flexible
     * component positioning. The layout includes:
     * <ul>
     *   <li>Title at the top</li>
     *   <li>Username and password fields with labels</li>
     *   <li>Login button</li>
     *   <li>Status label for feedback</li>
     *   <li>Info panel at the bottom with demo credentials</li>
     * </ul>
     * </p>
     */
    private void setupUI() {
        setBackground(PluginColors.BACKGROUND_MAIN);
        setBorder(new EmptyBorder(20, 40, 20, 40));

        // Main container panel
        JBPanel<JBPanel<?>> mainPanel = new JBPanel<>(new BorderLayout());
        mainPanel.setOpaque(false);


        // Top section - Logo and tagline
        JBPanel<JBPanel<?>> logoPanel = new JBPanel<>(new BorderLayout());
        logoPanel.setOpaque(false);
        logoPanel.setBorder(new EmptyBorder(0, 0, 30, 0));

        // Logo image
        Icon logoIcon = IconLoader.getIcon("/icons/_Logo.png", LoginPanel.class);
        JBLabel logoLabel = new JBLabel(logoIcon);
        logoLabel.setHorizontalAlignment(SwingConstants.CENTER);

        // Tagline
        JBLabel taglineLabel = new JBLabel(PluginMessages.get("login.tagline"));
        taglineLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        taglineLabel.setForeground(PluginColors.TEXT_SECONDARY);
        taglineLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JBPanel<JBPanel<?>> logoContainer = new JBPanel<>(new BorderLayout(0, 5));
        logoContainer.setOpaque(false);
        logoContainer.add(logoLabel, BorderLayout.CENTER);
        logoContainer.add(taglineLabel, BorderLayout.SOUTH);
        logoPanel.add(logoContainer, BorderLayout.CENTER);

        // Form panel with all inputs
        formPanel = new JBPanel<>(new GridBagLayout());
        formPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 0, 8, 0);
        gbc.gridx = 0;
        gbc.weightx = 1.0;

        // User ID Label
        gbc.gridy = 0;
        JBLabel userIdLabel = new JBLabel(PluginMessages.get("login.label.userId"));
        userIdLabel.setForeground(PluginColors.TEXT_PRIMARY);
        userIdLabel.setFont(new Font("Arial", Font.PLAIN, 11));
        formPanel.add(userIdLabel, gbc);


        Color bg = new Color(25, 26, 28);


        // User ID Field
        gbc.gridy = 1;
        usernameField.setPreferredSize(new Dimension(250, 35));
        styleTextField(usernameField);
        userIdView = new IconInputContainer(this.usernameField);
        Icon userIcon = IconLoader.getIcon("/icons/Icon_username.png", getClass());
        userIdView.setLeadingIcon(userIcon);
        userIdView.setTransparentMode(false);  // << remove background fill
        userIdView.setCornerRadius(12);       // << update radius
        userIdView.setBgColor(bg);
        userIdView.setBorderColor(new JBColor(0x3A3D41, 0x3A3D41));

        userIdView.setEnabled(true);
        formPanel.add(userIdView, gbc);

        //inline message error for userId

        usernameErrGbc = (GridBagConstraints) gbc.clone();
        usernameErrGbc.gridy = 2;
        usernameErrGbc.insets = new Insets(0, 0, 1, 0);
        usernameError.setForeground(new Color(0xD32F2F));
        usernameError.setFont(usernameError.getFont().deriveFont(Font.PLAIN, 11f));


        // Password Label
        gbc.gridy = 3;
        JBLabel passwordLabel = new JBLabel(PluginMessages.get("login.label.password"));
        passwordLabel.setForeground(PluginColors.TEXT_PRIMARY);
        passwordLabel.setFont(new Font("Arial", Font.PLAIN, 11));
        formPanel.add(passwordLabel, gbc);

        // Password Field
        gbc.gridy = 4;
        passwordField.setPreferredSize(new Dimension(250, 35));
        styleTextField(passwordField);
        passwordView = PasswordFieldFactory.createPassword(this.passwordField);
        passwordView.setTransparentMode(false);  // << remove background fill
        passwordView.setCornerRadius(12);       // << update radius
        passwordView.setEnabled(true);
        passwordView.setBgColor(bg);
        passwordView.setBorderColor(new JBColor(0x3A3D41, 0x3A3D41));
        formPanel.add(passwordView, gbc);


        passwordErrGbc = (GridBagConstraints) gbc.clone();
        passwordErrGbc.gridy = 5;
        passwordErrGbc.insets = new Insets(0, 0, 1, 0);
        passwordError.setForeground(new Color(0xD32F2F));
        passwordError.setFont(passwordError.getFont().deriveFont(Font.PLAIN, 11f));


        // Domain Label
        gbc.gridy = 6;
        JBLabel domainLabel = new JBLabel(PluginMessages.get("login.label.domain"));
        domainLabel.setForeground(PluginColors.TEXT_PRIMARY);
        domainLabel.setFont(new Font("Arial", Font.PLAIN, 11));
        formPanel.add(domainLabel, gbc);

        // Domain Combobox
        gbc.gridy = 7;


        domainCombo = new ComboBox<>();

        domainCombo.addItem(new DomainOption(DOMAIN_DEV_VDI, PluginMessages.get("login.domain.opt1")));
        domainCombo.addItem(new DomainOption(DOMAIN_LOCAL_WIN, PluginMessages.get("login.domain.opt2")));
        domainCombo.addItem(new DomainOption(DOMAIN_WSL, PluginMessages.get("login.domain.opt3")));
        domainCombo.addItem(new DomainOption(DOMAIN_MANUAL, PluginMessages.get("login.domain.opt4")));
        domainCombo.setPreferredSize(new Dimension(250, 35));

        domainCombo.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                javax.swing.JLabel c = (javax.swing.JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof DomainOption opt) c.setText(opt.text);
                return c;
            }
        });
        domainCombo.setForeground(bg);
        styleComboBox(domainCombo);
        domainCombo.setSelectedIndex(0);
        domainCombo.setEditable(true);
        syncComboEditorText(domainCombo);
        domainView = new IconInputContainer(domainCombo);
        Icon domainIcon = IconLoader.getIcon("/icons/Icon_local.png", getClass());
        domainView.setLeadingIcon(domainIcon);
        domainView.setCornerRadius(12);
        domainView.setEnabled(true);
        domainView.setBgColor(bg);
        domainView.setBorderColor(new JBColor(0x3A3D41, 0x3A3D41));
        formPanel.add(domainView, gbc);

        // IP Address Label
        gbc.gridy = 8;
        JBLabel ipLabel = new JBLabel(PluginMessages.get("login.label.ipAddress"));
        ipLabel.setForeground(PluginColors.TEXT_PRIMARY);
        ipLabel.setFont(new Font("Arial", Font.PLAIN, 11));
        formPanel.add(ipLabel, gbc);

        // IP Address Combobox
        gbc.gridy = 9;
        ipField = new JBTextField();
        ipView = new IconInputContainer(ipField);
        Icon addressIcon = IconLoader.getIcon("/icons/Icon_address.png", getClass());
        ipView.setCornerRadius(12);
        ipView.setLeadingIcon(addressIcon);
        ipView.setEnabled(true);
        ipView.setBgColor(bg);
        ipView.setBorderColor(new JBColor(0x3A3D41, 0x3A3D41));
        formPanel.add(ipView, gbc);

        // Server Port Label
        gbc.gridy = 10;
        JBLabel portLabel = new JBLabel(PluginMessages.get("login.label.serverPort"));
        portLabel.setForeground(PluginColors.TEXT_PRIMARY);
        portLabel.setFont(new Font("Arial", Font.PLAIN, 11));
        formPanel.add(portLabel, gbc);

        // Server Port Field
        gbc.gridy = 11;
        portField = new JBTextField();
        portField.setPreferredSize(new Dimension(250, 35));
//        styleTextField(portField);

        portView = new IconInputContainer(portField);
        portView.setCornerRadius(12);
        Icon portIcon = IconLoader.getIcon("/icons/Icon_port.png", getClass());
        portView.setLeadingIcon(portIcon);
        portView.setEnabled(true);
        ipView.setBgColor(bg);
        ipView.setBorderColor(new JBColor(0x3A3D41, 0x3A3D41));
        formPanel.add(portView, gbc);

        // --- Behavior: set defaults and toggle editable state ---
        domainCombo.addActionListener(e -> {
            syncComboEditorText(domainCombo);
            applyDomainSelection();
        });

        // Do first-time apply after UI is laid out to avoid race with LAF/editor install
        SwingUtilities.invokeLater(() -> {
            syncComboEditorText(domainCombo);
            applyDomainSelection();
        });



        // Stay Logged In / Auto Login Checkbox
        gbc.gridy = 12;
        gbc.insets = new Insets(15, 0, 5, 0);
        autoLoginCheckbox.setOpaque(false);
        autoLoginCheckbox.setForeground(PluginColors.TEXT_PRIMARY);
        autoLoginCheckbox.setFont(new Font("Arial", Font.PLAIN, 11));
        autoLoginCheckbox.setToolTipText("Save credentials securely and log in automatically on next startup");
        formPanel.add(autoLoginCheckbox, gbc);

        // Info label
        gbc.gridy = 13;
        gbc.insets = new Insets(0, 0, 15, 0);
        JBLabel infoLabel = new JBLabel(PluginMessages.get("login.info.firstLogin"));
        infoLabel.setForeground(PluginColors.TEXT_MUTED);
        infoLabel.setFont(new Font("Arial", Font.PLAIN, 10));
        formPanel.add(infoLabel, gbc);

        // Version label
        gbc.gridy = 14;
        gbc.insets = new Insets(0, 0, 15, 0);
        JBLabel versionLabel = new JBLabel(PluginMessages.get("login.version"));
        versionLabel.setForeground(PluginColors.TEXT_QUATERNARY);
        versionLabel.setFont(new Font("Arial", Font.PLAIN, 9));
        formPanel.add(versionLabel, gbc);

        // Login Button
        gbc.gridy = 15;
        gbc.insets = new Insets(5, 0, 5, 0);
        loginButton.setPreferredSize(new Dimension(250, 40));
        styleLoginButton(loginButton);
        loginButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleLogin();
            }
        });

        IconInputContainer btnWrap = new IconInputContainer(loginButton);
        btnWrap.setCornerRadius(12);
        btnWrap.setBgColor(PluginColors.BUTTON_PRIMARY_BG);
        formPanel.add(btnWrap, gbc);

        // Status Label
        gbc.gridy = 16;
        gbc.insets = new Insets(5, 0, 10, 0);
        statusLabel.setForeground(PluginColors.STATUS_ERROR); // Red for errors
        statusLabel.setFont(new Font("Arial", Font.PLAIN, 11));
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
        formPanel.add(statusLabel, gbc);

        // Bottom buttons panel
        JBPanel<JBPanel<?>> bottomPanel = new JBPanel<>(new GridLayout(2, 1, 0, 10));
        bottomPanel.setOpaque(false);
        bottomPanel.setBorder(new EmptyBorder(0, 0, 0, 0));

        // Cancel button
        cancelButton.setPreferredSize(new Dimension(250, 35));
        styleCancelButton(cancelButton);
        IconInputContainer cancelWrap = new IconInputContainer(cancelButton);
        cancelWrap.setCornerRadius(12);
        cancelWrap.setBgColor(PluginColors.BUTTON_SECONDARY_BG);
        bottomPanel.add(cancelWrap);

        // Exit button
        exitButton.setPreferredSize(new Dimension(250, 35));
        styleExitButton(exitButton);
        IconInputContainer exitlWrap = new IconInputContainer(exitButton);
        exitlWrap.setCornerRadius(12);
        exitlWrap.setBorderColor(Color.red);
        bottomPanel.add(exitlWrap);

        gbc.gridy = 17;
        gbc.insets = new Insets(10, 0, 0, 0);
        formPanel.add(bottomPanel, gbc);


        int FORM_WIDTH = 420; // choose 340/360/400/420 to match your design

        fixWidth(formPanel, FORM_WIDTH);

        // Center inside an outer panel so it doesn't hug the left edge
        JPanel outer = new JPanel(new GridBagLayout()); // centers child by default
        outer.add(formPanel);

        // If this is inside a DialogWrapper, return `outer` from createCenterPanel()
        // If this is a toolwindow tab/content, add `outer` as the content component

        // Add all panels to main panel
        mainPanel.add(logoPanel, BorderLayout.NORTH);
        mainPanel.add(formPanel, BorderLayout.CENTER);

        add(mainPanel, BorderLayout.CENTER);

        // Enable Enter key on password field to trigger login
        passwordField.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleLogin();
            }
        });
    }

    private static void syncComboEditorText(ComboBox<DomainOption> combo) {
        if (!combo.isEditable()) return;
        Component ed = combo.getEditor().getEditorComponent();
        if (!(ed instanceof com.intellij.ui.components.JBTextField tf)) return;

        Object sel = combo.getSelectedItem();
        String txt = (sel instanceof DomainOption opt) ? opt.text : (sel != null ? sel.toString() : "");
        // Only set if different to avoid firing extra events / losing caret
        if (!txt.equals(tf.getText())) {
            tf.setText(txt);
            tf.setCaretPosition(0); // optional, keep caret at start like a label
        }
    }


    private static void fixWidth(JComponent c, int width) {
        Dimension pref = c.getPreferredSize();
        int h = Math.max(pref.height, 1);
        Dimension fixedW = new Dimension(width, h);
        c.setPreferredSize(fixedW);
        c.setMinimumSize(new Dimension(width, 0));               // never narrower
        c.setMaximumSize(new Dimension(width, Integer.MAX_VALUE)); // never wider
    }

    private boolean validateUsername() {
        String u = usernameField.getText().trim();
        if (u.isEmpty()) {
            usernameError.setText("Username is required");
            showUsernameError();
            return false;
        }
        if (u.length() < 3) {
            usernameError.setText("Username must be at least 3 characters");
            showUsernameError();
            return false;
        }
        usernameError.setText(" ");
        usernameField.setBorder(UIManager.getBorder("TextField.border"));
        hideUsernameError();
        return true;
    }

    private void showUsernameError() {
        if (usernameError.getParent() == null) {
            userIdView.setError(true);
            formPanel.add(usernameError, usernameErrGbc); // add only now
            formPanel.revalidate();
            formPanel.repaint();
        }
    }

    private void hideUsernameError() {
        if (usernameError.getParent() != null) {
            userIdView.setError(false);
            formPanel.remove(usernameError);
            formPanel.revalidate();
            formPanel.repaint();
        }
    }

    private void showPasswordError() {
        if (passwordError.getParent() == null) {
            passwordView.setError(true);
            formPanel.add(passwordError, passwordErrGbc);
            formPanel.revalidate();
            formPanel.repaint();
        }
    }

    private void hidePasswordError() {
        if (passwordError.getParent() != null) {
            formPanel.remove(passwordError);
            formPanel.revalidate();
            formPanel.repaint();
        }
    }

    private boolean validatePassword() {
        char[] pw = passwordField.getPassword();
        if (pw.length == 0) {
            passwordError.setText("Password is required");
            showPasswordError();
            return false;
        }
        passwordError.setText(" ");
        hidePasswordError();
        return true;
    }

    private void wireLiveValidation() {
        javax.swing.event.DocumentListener dl = new javax.swing.event.DocumentListener() {
            void run() {
                validateUsername();
                validatePassword();
            }

            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                run();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                run();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                run();
            }
        };
        usernameField.getDocument().addDocumentListener(dl);
        passwordField.getDocument().addDocumentListener(dl);
    }


    /**
     * Styles a text field to match the modern dark theme
     */
    private void styleTextField(JTextField field) {
        field.setBackground(PluginColors.FIELD_BACKGROUND);
        field.setForeground(PluginColors.TEXT_PRIMARY);
        field.setCaretColor(PluginColors.TEXT_PRIMARY);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PluginColors.FIELD_BORDER, 1),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));
        field.setFont(new Font("Arial", Font.PLAIN, 12));
    }

    /**
     * Styles a combobox to match the modern dark theme
     */
    private void styleComboBox(ComboBox<?> combo) {
        combo.setBackground(new Color(25, 26, 28));
        combo.setForeground(new Color(25, 26, 28));
        combo.setBorder(BorderFactory.createLineBorder(PluginColors.FIELD_BORDER, 1));
        combo.setFont(new Font("Arial", Font.PLAIN, 12));
    }

    /**
     * Styles the login button with blue background
     */
    private void styleLoginButton(JButton button) {
        button.setBackground(PluginColors.BUTTON_PRIMARY_BG);
        button.setForeground(PluginColors.BUTTON_PRIMARY_FG);
        button.setFont(new Font("Arial", Font.BOLD, 13));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
    }

    /**
     * Styles the cancel button
     */
    private void styleCancelButton(JButton button) {
        button.setBackground(PluginColors.BUTTON_SECONDARY_BG);
        button.setForeground(PluginColors.BUTTON_SECONDARY_FG);
        button.setFont(new Font("Arial", Font.PLAIN, 12));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
    }

    /**
     * Styles the exit button with red theme
     */
    private void styleExitButton(JButton button) {
        button.setBackground(PluginColors.BUTTON_DANGER_BG);
        button.setForeground(PluginColors.BUTTON_DANGER_FG);
        button.setFont(new Font("Arial", Font.PLAIN, 12));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createLineBorder(PluginColors.BUTTON_DANGER_FG, 1));
        button.setOpaque(true);
    }

    /**
     * Handles the login button click or Enter key press.
     * <p>
     * This method:
     * <ol>
     *   <li>Retrieves and trims the username</li>
     *   <li>Retrieves the password</li>
     *   <li>Validates that both are non-empty</li>
     *   <li>Shows "Authenticating..." status</li>
     *   <li>Disables the login button to prevent double-submission</li>
     *   <li>Invokes the login callback with credentials</li>
     * </ol>
     * </p>
     *
     * <h3>Validation:</h3>
     * <p>
     * If either username or password is empty, shows an error message
     * and does not invoke the callback. This is client-side validation
     * to prevent unnecessary server calls.
     * </p>
     */
    private void handleLogin() {

        boolean uOk = validateUsername();
        boolean pOk = validatePassword();
        if (!uOk || !pOk) {
            if (!uOk) usernameField.requestFocusInWindow();
            else passwordField.requestFocusInWindow();
            return;
        }

        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        // Validate input
        if (username.isEmpty() || password.isEmpty()) {
            statusLabel.setText("Please enter username and password");
            return;
        }

        // Show authenticating status
        statusLabel.setText("Authenticating...");
        loginButton.setEnabled(false);

        // Invoke callback (this will trigger authentication in the parent)
        loginCallback.onLogin(username, password);
    }

    /**
     * Returns whether the "Auto Login" checkbox is checked.
     * Called by the parent after successful authentication to decide
     * whether to persist credentials.
     *
     * @return true if the user wants to save credentials for auto login
     */
    public boolean isAutoLoginChecked() {
        return autoLoginCheckbox.isSelected();
    }

    /**
     * Shows an error message on the status label.
     * <p>
     * This method is called by the parent (CodeAnalyzerToolWindowContent)
     * when authentication fails. It:
     * <ul>
     *   <li>Displays the error message in red</li>
     *   <li>Re-enables the login button so user can try again</li>
     * </ul>
     * </p>
     *
     * @param message The error message to display (must not be null)
     */
    public void showError(String message) {
        if (message == null) {
            message = "An error occurred";
        }
        statusLabel.setText(message);
        loginButton.setEnabled(true);
    }

    /**
     * Resets the form to its initial state.
     * <p>
     * This method:
     * <ul>
     *   <li>Clears the username field</li>
     *   <li>Clears the password field</li>
     *   <li>Clears the status label</li>
     *   <li>Re-enables the login button</li>
     * </ul>
     * Useful when returning to the login screen after logout.
     * </p>
     */
    public void resetForm() {
        usernameField.setText("");
        passwordField.setText("");
        statusLabel.setText("");
        loginButton.setEnabled(true);
    }
}

