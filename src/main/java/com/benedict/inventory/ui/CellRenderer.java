package com.benedict.inventory.ui;

import javax.swing.BorderFactory;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Component;
import java.awt.Font;
import java.math.BigDecimal;
import java.util.function.Function;

/** Draws text cells with padding and the theme's colours, and money as GH₵. */
final class CellRenderer extends DefaultTableCellRenderer {

    private final Function<BigDecimal, String> money;

    CellRenderer(Function<BigDecimal, String> money) {
        this.money = money;
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus,
                                                   int row, int column) {
        Object shown = value instanceof BigDecimal amount ? money.apply(amount) : value;
        super.getTableCellRendererComponent(table, shown, selected, false, row, column);
        Theme theme = Theme.current();
        setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        setHorizontalAlignment(value instanceof Number ? SwingConstants.RIGHT : SwingConstants.LEFT);
        setBackground(selected ? theme.selection : (row % 2 == 0 ? theme.surface : theme.surfaceAlt));
        setForeground(column == 0 ? theme.muted : theme.text);
        setFont(Theme.font(column == 1 ? Font.BOLD : Font.PLAIN, 13f));
        return this;
    }
}
