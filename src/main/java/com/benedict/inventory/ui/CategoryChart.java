package com.benedict.inventory.ui;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.util.Map;
import java.util.function.Function;

/** Horizontal bars of stock value per category, largest first as the service returns them. */
final class CategoryChart extends JComponent {

    private Map<String, BigDecimal> data = Map.of();
    private final Function<BigDecimal, String> money;

    CategoryChart(Function<BigDecimal, String> money) {
        this.money = money;
        setOpaque(false);
    }

    void setData(Map<String, BigDecimal> data) {
        this.data = data;
        setPreferredSize(new Dimension(240, Math.max(1, data.size()) * 46));
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Theme theme = Theme.current();
        Graphics2D g2 = Ui.smooth(g);
        BigDecimal max = data.values().stream().max(BigDecimal::compareTo).orElse(BigDecimal.ONE);
        if (max.signum() == 0) {
            max = BigDecimal.ONE;
        }
        Color[] palette = {theme.primary, theme.okText, theme.lowText, theme.outText, theme.muted};
        int y = 0, i = 0, w = getWidth();
        for (Map.Entry<String, BigDecimal> entry : data.entrySet()) {
            g2.setFont(Theme.font(Font.PLAIN, 12.5f));
            g2.setColor(theme.text);
            g2.drawString(entry.getKey(), 0, y + 14);
            String value = money.apply(entry.getValue());
            g2.setColor(theme.muted);
            g2.drawString(value, w - g2.getFontMetrics().stringWidth(value), y + 14);
            double share = entry.getValue().doubleValue() / max.doubleValue();
            g2.setColor(theme.line);
            g2.fill(new RoundRectangle2D.Float(0, y + 22, w, 8, 8, 8));
            g2.setColor(palette[i % palette.length]);
            g2.fill(new RoundRectangle2D.Float(0, y + 22, (float) Math.max(8, w * share), 8, 8, 8));
            y += 46;
            i++;
        }
        g2.dispose();
    }
}
