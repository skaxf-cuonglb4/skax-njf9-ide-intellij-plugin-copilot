package com.nexcore.nexcore.ui;

import com.intellij.ui.JBColor;
import com.intellij.util.ui.JBUI;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class IconInputContainer extends JPanel {
    private final JLabel leadingLabel = new JLabel();
    private final JLabel trailingLabel = new JLabel();
    private final JComponent core;

    // Visual defaults (tuned to your mock)
    private int arc = JBUI.scale(12);                             // corner radius
    private Color bgColor = new JBColor(new Color(0x000000), new Color(0x2B2D30)); // filled dark
    private Color borderColor = new JBColor(0x3A3D41, 0x3A3D41);  // subtle border
    private Color focusColor = new JBColor(0x6C63FF, 0x7D73FF);   // purple focus ring
    private Color errorColor = new JBColor(0xD93025, 0xF28B82);   // error border
    private Color disabledBg = new JBColor(0x000000, 0x2A2C30);   // disabled fill
    private Color disabledBorder = new JBColor(0x4A4D52, 0x4A4D52);

    private boolean focused = false;
    private boolean error = false;
    private boolean transparentMode = false; // keep false for this design (filled look)

    public IconInputContainer(JComponent core) {
        super(new BorderLayout());
        this.core = core;

        setOpaque(false);
        setBorder(JBUI.Borders.empty());
        setPreferredSize(new Dimension(0, JBUI.scale(40)));

        if (core instanceof JTextField tf) {
            tf.setBorder(JBUI.Borders.empty(6, 10));
            tf.setOpaque(false);
        } else {
            core.setBorder(JBUI.Borders.empty(6, 10));
            core.setOpaque(false);
        }

        JPanel west = new JPanel(new BorderLayout());
        west.setOpaque(false);
        leadingLabel.setBorder(JBUI.Borders.empty(0, 10, 0, 6));
        west.add(leadingLabel, BorderLayout.CENTER);

        JPanel east = new JPanel(new BorderLayout());
        east.setOpaque(false);
        trailingLabel.setBorder(JBUI.Borders.empty(0, 6, 0, 10));
        east.add(trailingLabel, BorderLayout.CENTER);

        add(west, BorderLayout.WEST);
        add(core, BorderLayout.CENTER);
        add(east, BorderLayout.EAST);

        core.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { focused = true; repaint(); }
            @Override public void focusLost(FocusEvent e)   { focused = false; repaint(); }
        });
        addMouseListener(new MouseAdapter() {});
    }

    // API
    public void setLeadingIcon(Icon icon) {
        leadingLabel.setIcon(icon);
        leadingLabel.setVisible(icon != null);
        revalidate(); repaint();
    }
    public void setTrailingIcon(Icon icon) {
        trailingLabel.setIcon(icon);
        trailingLabel.setVisible(icon != null);
        revalidate(); repaint();
    }
    public void setTrailingClickable(Runnable action, String tooltip) {
        if (action == null) return;
        trailingLabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (tooltip != null) trailingLabel.setToolTipText(tooltip);
        for (MouseListener ml : trailingLabel.getMouseListeners()) {
            trailingLabel.removeMouseListener(ml);
        }
        trailingLabel.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { action.run(); }
        });
    }
    public JLabel getTrailingLabel() { return trailingLabel; }
    public JComponent getCore() { return core; }

    // Styling controls
    public void setError(boolean error) { this.error = error; repaint(); }
    public void setCornerRadius(int px) { this.arc = JBUI.scale(px); repaint(); }
    public void setBgColor(Color c) { this.bgColor = c; repaint(); }
    public void setBorderColor(Color c) { this.borderColor = c; repaint(); }
    public void setFocusColor(Color c) { this.focusColor = c; repaint(); }
    public void setErrorColor(Color c) { this.errorColor = c; repaint(); }
    public void setTransparentMode(boolean on) { this.transparentMode = on; repaint(); }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        var g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();

            // Background fill (skip if transparent)
            if (!transparentMode) {
                Color fill = isEnabled() ? bgColor : disabledBg;
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
            }

            // Border (error > focus > normal) — disabled uses disabledBorder
            if (!isEnabled()) {
                g2.setColor(disabledBorder);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
                return;
            }

            if (error) {
                g2.setColor(errorColor);
                g2.setStroke(new BasicStroke(1.4f));
                g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
            } else if (focused) {
                // focus ring
                g2.setColor(focusColor);
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(1, 1, w - 3, h - 3, arc, arc);
                // base border
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
            } else {
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
            }
        } finally {
            g2.dispose();
        }
    }


    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);

        // Propagate to the core control (JBTextField/JBPasswordField/JComboBox editor)
        if (core != null) {
            core.setEnabled(enabled);

            // If it’s a combo box, also sync the editor component
            if (core instanceof JComboBox<?> combo && combo.isEditable()) {
                Component editor = combo.getEditor().getEditorComponent();
                if (editor != null) editor.setEnabled(enabled);
            }
        }

        // Optionally dim icons when disabled
//        leadingLabel.setEnabled(enabled);
        trailingLabel.setEnabled(enabled);

        // Repaint to switch to disabled colors in paintComponent
        repaint();
    }

}