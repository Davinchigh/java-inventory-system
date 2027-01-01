package com.benedict.inventory.ui;

import com.benedict.inventory.model.Product;
import com.benedict.inventory.model.StockMovement;
import com.benedict.inventory.service.Inventory;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * The latest few stock movements shown beside the table.
 *
 * The full log is in {@link HistoryDialog}. This panel only needs the newest rows.
 */
final class RecentMovements extends JPanel {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("d MMM, HH:mm");
    private static final int SHOWN = 6;

    private final Theme theme = Theme.current();

    RecentMovements() {
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
    }

    void refresh(Inventory inventory) {
        removeAll();
        List<StockMovement> history = inventory.history();
        int shown = 0;
        for (int i = history.size() - 1; i >= 0 && shown < SHOWN; i--, shown++) {
            add(row(inventory, history.get(i)));
        }
        if (shown == 0) {
            add(Ui.label("No movements yet.", theme.muted, Font.PLAIN, 12.5f));
        }
        revalidate();
        repaint();
    }

    private JPanel row(Inventory inventory, StockMovement movement) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
        String name = inventory.find(movement.sku()).map(Product::getName).orElse(movement.sku());
        JPanel left = new JPanel(new GridLayout(2, 1));
        left.setOpaque(false);
        left.add(Ui.label(shorten(name, 26), theme.text, Font.PLAIN, 12.5f));
        left.add(Ui.label(movement.type().label() + ", " + movement.time().format(WHEN), theme.muted, Font.PLAIN, 11.5f));
        String change = (movement.change() > 0 ? "+" : "") + movement.change();
        JLabel delta = Ui.label(change,
                movement.change() > 0 ? theme.okText : movement.change() < 0 ? theme.outText : theme.muted,
                Font.BOLD, 13f);
        delta.setHorizontalAlignment(SwingConstants.RIGHT);
        row.add(left, BorderLayout.CENTER);
        row.add(delta, BorderLayout.EAST);
        return row;
    }

    private static String shorten(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }
}
