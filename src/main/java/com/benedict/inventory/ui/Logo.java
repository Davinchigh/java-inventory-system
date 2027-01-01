package com.benedict.inventory.ui;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

/** The app's mark: a box with a rising stock line, in the primary colour. */
final class Logo extends JComponent {

    Logo() {
        setPreferredSize(new Dimension(34, 34));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Theme theme = Theme.current();
        Graphics2D g2 = Ui.smooth(g);
        g2.setColor(theme.primary);
        g2.fill(new RoundRectangle2D.Float(0, 0, 33, 33, 10, 10));
        g2.setColor(theme.primaryText);
        g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawRoundRect(8, 12, 17, 13, 3, 3);
        g2.drawLine(8, 17, 25, 17);
        g2.drawLine(13, 8, 16, 11);
        g2.drawLine(16, 11, 20, 7);
        g2.dispose();
    }
}
