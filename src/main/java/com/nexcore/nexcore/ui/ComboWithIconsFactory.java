package com.nexcore.nexcore.ui;

import com.intellij.openapi.ui.ComboBox;
import com.intellij.openapi.util.IconLoader;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.JBTextField;
import com.intellij.util.ui.JBUI;

import javax.swing.*;
import java.awt.*;

public class ComboWithIconsFactory {

    public static <T> IconInputContainer createCombo(
            JComboBox<T> combo,
            Icon leadingIcon,
            Icon trailingChevron,
            boolean allowTyping // false = selection only, true = editable
    ) {
        combo.setEditable(true);
        Component editorComp = combo.getEditor().getEditorComponent();
        if (editorComp instanceof JBTextField tf) {
            tf.setBorder(JBUI.Borders.empty(6, 10));
            tf.setOpaque(false);
            tf.setEditable(allowTyping);
            if (!allowTyping) {
                tf.setFocusable(false); // behaves like a display-only input
            }
        }

        IconInputContainer container = new IconInputContainer(combo);
        container.setLeadingIcon(leadingIcon);
        container.setTrailingIcon(trailingChevron);
        container.setTrailingClickable(() -> {
            if (combo.isPopupVisible()) combo.hidePopup(); else combo.showPopup();
        }, "Open");

        // style (border + background). Tweak as you like:
        container.setBackground(new JBColor(
                new Color(0x1E1F22),  // light
                new Color(0x242529)   // dark
        ));

        return container;
    }

    public static IconInputContainer createDomainCombo(ComboBox<?> domainCombo) {
        Icon domainIcon  = IconLoader.getIcon("/icons/domain.svg", ComboWithIconsFactory.class);
        Icon chevronDown = IconLoader.getIcon("/icons/chevronDown.svg", ComboWithIconsFactory.class);
        return createCombo(domainCombo, domainIcon, chevronDown, false);
    }

}