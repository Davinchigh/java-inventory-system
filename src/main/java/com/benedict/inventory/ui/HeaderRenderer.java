package com.benedict.inventory.ui;

import javax.swing.BorderFactory;
import javax.swing.SwingConstants;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Component;
import java.awt.Font;
import java.math.BigDecimal;
import java.util.Locale;

/** Quiet, small-caps column headers on the table's tinted header row. */
final class HeaderRenderer extends DefaultTableCellRenderer {

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus,
                                                   int row, int column) {
        super.getTableCellRendererComponent(table, value == null ? "" : value.toString().toUpperCase(Locale.ROOT),
                false, false, row, column);
        Theme theme = Theme.current();
        setBackground(theme.surfaceAlt);
        setForeground(theme.muted);
        setFont(Theme.font(Font.BOLD, 11f));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, theme.line),
                BorderFactory.createEmptyBorder(0, 12, 0, 12)));
        Class<?> type = table.getModel().getColumnClass(table.convertColumnIndexToModel(column));
        setHorizontalAlignment(Number.class.isAssignableFrom(type) || type == BigDecimal.class
                ? SwingConstants.RIGHT : SwingConstants.LEFT);
        return this;
    }
}
