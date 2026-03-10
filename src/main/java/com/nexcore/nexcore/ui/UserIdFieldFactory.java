package com.nexcore.nexcore.ui;

import com.intellij.openapi.util.IconLoader;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.JBTextField;
import com.intellij.util.ui.JBUI;

import javax.swing.*;

public class UserIdFieldFactory {

    public static IconInputContainer createUserId() {
        JBTextField tf = new JBTextField();
        tf.setColumns(24);
        tf.getEmptyText().setText("User ID"); // placeholder

        Icon userIcon = IconLoader.getIcon("/icons/user.svg", UserIdFieldFactory.class);

        IconInputContainer container = new IconInputContainer(tf);
        container.setLeadingIcon(userIcon);

        // Optional: style to match your dark filled look with thin border
        container.setBackground(JBColor.PanelBackground);
        container.setBorder(JBUI.Borders.compound(
                JBUI.Borders.customLine(JBColor.border(), 1),
                JBUI.Borders.empty(2)
        ));

        return container;
    }
}
