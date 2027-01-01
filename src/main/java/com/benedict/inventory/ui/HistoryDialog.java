package com.benedict.inventory.ui;

import com.benedict.inventory.model.StockMovement;
import com.benedict.inventory.service.Inventory;

import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.Dimension;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Shows every stock movement, newest first.
 *
 * The main window only keeps the latest few in the side panel, so this dialog is the full log.
 */
final class HistoryDialog {

    private HistoryDialog() {
    }

    static void show(JFrame owner, Inventory inventory) {
        DefaultTableModel model = new DefaultTableModel(
                new String[]{"When", "SKU", "What", "Change", "Balance", "Note"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        DateTimeFormatter when = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm");
        List<StockMovement> history = inventory.history();
        for (int i = history.size() - 1; i >= 0; i--) {
            StockMovement movement = history.get(i);
            model.addRow(new Object[]{
                    movement.time().format(when),
                    movement.sku(),
                    movement.type().label(),
                    (movement.change() > 0 ? "+" : "") + movement.change(),
                    movement.balanceAfter(),
                    movement.note()
            });
        }

        Theme theme = Theme.current();
        JTable historyTable = new JTable(model);
        historyTable.setRowHeight(30);
        historyTable.setShowGrid(false);
        historyTable.setIntercellSpacing(new Dimension(0, 0));
        historyTable.getTableHeader().setDefaultRenderer(new HeaderRenderer());
        CellRenderer cell = new CellRenderer(Money::format);
        for (int i = 0; i < historyTable.getColumnCount(); i++) {
            historyTable.getColumnModel().getColumn(i).setCellRenderer(cell);
        }

        JDialog dialog = new JDialog(owner, "Stock history", true);
        JScrollPane scroll = new JScrollPane(historyTable);
        scroll.getViewport().setBackground(theme.surface);
        dialog.add(scroll);
        dialog.setSize(780, 440);
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }
}
