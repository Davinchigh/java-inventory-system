package com.benedict.inventory.ui;

import javax.swing.JLabel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Small drawing helpers shared by the hand-drawn widgets.
 *
 * The widgets themselves live in their own classes so this file stays a toolkit, not a catalogue.
 */
final class Ui {

    private Ui() {
    }

    static Graphics2D smooth(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }

    static JLabel label(String text, Color color, int style, float size) {
        JLabel label = new JLabel(text);
        label.setForeground(color);
        label.setFont(Theme.font(style, size));
        return label;
    }
}
