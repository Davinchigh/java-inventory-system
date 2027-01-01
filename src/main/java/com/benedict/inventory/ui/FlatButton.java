package com.benedict.inventory.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/** A flat rounded button: filled for the main action, outlined for the rest. */
final class FlatButton extends JButton {

    private final boolean primary;
    private boolean hover;

    FlatButton(String text, boolean primary) {
        super(text);
        this.primary = primary;
        setFont(Theme.font(Font.BOLD, 13f));
        setFocusPainted(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setMargin(new Insets(0, 0, 0, 0));
        setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                repaint();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Theme theme = Theme.current();
        Graphics2D g2 = Ui.smooth(g);
        float w = getWidth() - 1, h = getHeight() - 1;
        boolean on = isEnabled();
        if (primary) {
            Color fill = on ? (hover ? theme.primary.brighter() : theme.primary) : theme.line;
            g2.setColor(fill);
            g2.fill(new RoundRectangle2D.Float(0, 0, w, h, 10, 10));
            setForeground(on ? theme.primaryText : theme.muted);
        } else {
            g2.setColor(hover && on ? theme.surfaceAlt : theme.surface);
            g2.fill(new RoundRectangle2D.Float(0, 0, w, h, 10, 10));
            g2.setColor(hover && on ? theme.primary : theme.line);
            g2.draw(new RoundRectangle2D.Float(0, 0, w, h, 10, 10));
            setForeground(on ? theme.text : theme.muted);
        }
        if (isFocusOwner()) {
            g2.setColor(theme.primary);
            g2.setStroke(new BasicStroke(2f));
            g2.draw(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 10, 10));
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
