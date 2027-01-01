package com.benedict.inventory.ui;

import com.benedict.inventory.model.Product;

import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

/** The quantity with a small bar showing how full the shelf is against twice the reorder level. */
final class StockBarRenderer extends JComponent implements TableCellRenderer {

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
        int quantity = product.getQuantity();
        String text = String.format("%,d", quantity);
        g2.setFont(Theme.font(Font.BOLD, 13f));
        FontMetrics metrics = g2.getFontMetrics();
        int textX = getWidth() - 12 - metrics.stringWidth(text);
        g2.setColor(theme.text);
        g2.drawString(text, textX, (getHeight() + metrics.getAscent() - metrics.getDescent()) / 2);
        int barW = Math.max(24, textX - 22), barH = 6, y = (getHeight() - barH) / 2;
        double full = Math.max(1, product.getReorderLevel() * 2.0);
        double share = Math.min(1, quantity / full);
        g2.setColor(theme.line);
        g2.fill(new RoundRectangle2D.Float(12, y, barW, barH, barH, barH));
        g2.setColor(quantity == 0 ? theme.outText : product.isLowStock() ? theme.lowText : theme.okText);
        g2.fill(new RoundRectangle2D.Float(12, y, (float) Math.max(quantity == 0 ? 0 : barH, barW * share),
                barH, barH, barH));
        g2.dispose();
    }
}
