package com.nexcore.nexcore.ui;

import com.intellij.openapi.util.IconLoader;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.JBPasswordField;
import com.intellij.util.ui.JBUI;

import javax.swing.*;

public class PasswordFieldFactory {

    public static IconInputContainer createPassword(JBPasswordField passwordField) {
        // Placeholder (optional)
        passwordField.getEmptyText().setText("Password");

        // Capture the component's default echo char
        char defaultEcho = passwordField.getEchoChar();
        // Fallback in rare cases where it's 0 (e.g., UI not installed yet)
        if (defaultEcho == 0) {
            Object v = UIManager.get("PasswordField.echoChar"); // may be Character on some LAFs
            if (v instanceof Character ch) defaultEcho = ch;
            if (defaultEcho == 0) defaultEcho = '*';
        }

        Icon lockIcon = IconLoader.getIcon("/icons/Icon_lock.png", PasswordFieldFactory.class);
        Icon eye      = IconLoader.getIcon("/icons/Icon_eye.png", PasswordFieldFactory.class);
        Icon eyeOff   = IconLoader.getIcon("/icons/Icon_eye.png", PasswordFieldFactory.class);

        IconInputContainer container = new IconInputContainer(passwordField);
        container.setLeadingIcon(lockIcon);
        container.setTrailingIcon(eyeOff);

        final char finalDefaultEcho = defaultEcho;
        container.setTrailingClickable(new Runnable() {
            boolean showing = passwordField.getEchoChar() == 0; // current state

            @Override public void run() {
                showing = !showing;
                if (showing) {
                    passwordField.setEchoChar((char) 0);   // unmask
                    container.getTrailingLabel().setIcon(eye);
                } else {
                    passwordField.setEchoChar(finalDefaultEcho); // mask
                    container.getTrailingLabel().setIcon(eyeOff);
                }
            }
        }, "Show/Hide password");

        return container;
    }
}