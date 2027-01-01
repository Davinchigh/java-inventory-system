package com.benedict.inventory.ui;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.geom.RoundRectangle2D;

/** A rounded surface with a hairline border, used for summary cards, the table and the side panel. */
final class Card extends JPanel {

    private final int radius;

    Card(LayoutManager layout, int radius) {
        super(layout);
        this.radius = radius;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Theme theme = Theme.current();
        Graphics2D g2 = Ui.smooth(g);
        if (!theme.dark) {
            // A faint shadow so the card lifts off the light background.
            g2.setColor(new Color(18, 24, 38, 10));
            g2.fill(new RoundRectangle2D.Float(0, 2, getWidth() - 1, getHeight() - 2, radius, radius));
        }
        g2.setColor(theme.surface);
        g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 3, radius, radius));
        g2.setColor(theme.line);
        g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 3, radius, radius));
        g2.dispose();
    }
}
