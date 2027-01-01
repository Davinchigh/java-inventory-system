package com.benedict.inventory.ui;

import com.benedict.inventory.model.Product;

import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

/** "In stock", "Low stock" or "Out of stock" as a coloured pill. */
final class StatusPillRenderer extends JComponent implements TableCellRenderer {

    private Product product;
    private boolean selected;
    private int row;

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean focus,
                                                   int row, int column) {
        this.product = ((ProductTableModel) table.getModel()).rowAt(table.convertRowIndexToModel(row));
        this.selected = isSelected;
        this.row = row;
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Theme theme = Theme.current();
        Graphics2D g2 = Ui.smooth(g);
        g2.setColor(selected ? theme.selection : (row % 2 == 0 ? theme.surface : theme.surfaceAlt));
        g2.fillRect(0, 0, getWidth(), getHeight());
        boolean out = product.getQuantity() == 0, low = product.isLowStock();
        String text = out ? "Out of stock" : low ? "Low stock" : "In stock";
        g2.setFont(Theme.font(Font.BOLD, 12f));
        FontMetrics metrics = g2.getFontMetrics();
        int w = metrics.stringWidth(text) + 24, h = 22, x = 12, y = (getHeight() - h) / 2;
        g2.setColor(out ? theme.outFill : low ? theme.lowFill : theme.okFill);
        g2.fill(new RoundRectangle2D.Float(x, y, w, h, h, h));
        Color ink = out ? theme.outText : low ? theme.lowText : theme.okText;
        g2.setColor(ink);
        g2.fillOval(x + 9, y + h / 2 - 3, 6, 6);
        g2.drawString(text, x + 19, y + (h + metrics.getAscent() - metrics.getDescent()) / 2);
        g2.dispose();
    }
}
