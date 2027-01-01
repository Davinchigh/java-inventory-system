package com.benedict.inventory.ui;

import com.benedict.inventory.model.Product;
import com.benedict.inventory.service.Inventory.ReorderLine;
import com.benedict.inventory.service.Inventory;

import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.List;

/**
 * The four totals above the table: products, units, stock value, and how many need reordering.
 *
 * The window asks this panel to refresh. The panel reads the numbers from {@link Inventory}.
 */
final class SummaryCards extends JPanel {

    private final Theme theme = Theme.current();
    private final JLabel productsLabel = statValue();
    private final JLabel productsNote = statNote();
    private final JLabel unitsLabel = statValue();
    private final JLabel unitsNote = statNote();
    private final JLabel valueLabel = statValue();
    private final JLabel valueNote = statNote();
    private final JLabel lowStockLabel = statValue();
    private final JLabel lowStockNote = statNote();

    SummaryCards() {
        super(new GridLayout(1, 4, 12, 0));
        setOpaque(false);
        add(stat("Products", productsLabel, productsNote, null));
        add(stat("Units in stock", unitsLabel, unitsNote, null));
        add(stat("Stock value", valueLabel, valueNote, null));
        add(stat("Need reordering", lowStockLabel, lowStockNote, theme.lowText));
    }

    void refresh(Inventory inventory) {
        List<Product> all = inventory.all();
        List<String> categories = inventory.categories();
        productsLabel.setText(String.valueOf(all.size()));
        productsNote.setText("in " + categories.size() + (categories.size() == 1 ? " category" : " categories"));
        unitsLabel.setText(String.format("%,d", inventory.totalUnits()));
        long empty = all.stream().filter(p -> p.getQuantity() == 0).count();
        unitsNote.setText(empty == 0 ? "nothing out of stock" : empty + " product" + (empty == 1 ? "" : "s") + " out of stock");
        valueLabel.setText(Money.format(inventory.totalValue()));
        valueNote.setText("at current unit prices");
        List<ReorderLine> plan = inventory.reorderPlan();
        lowStockLabel.setText(String.valueOf(plan.size()));
        BigDecimal cost = plan.stream().map(ReorderLine::cost).reduce(BigDecimal.ZERO, BigDecimal::add);
        lowStockNote.setText(plan.isEmpty() ? "all stocked up" : "about " + Money.format(cost) + " to restock");
        lowStockLabel.setForeground(plan.isEmpty() ? theme.text : theme.lowText);
    }

    private Card stat(String title, JLabel value, JLabel note, Color accent) {
        Card card = new Card(new BorderLayout(0, 2), 16);
        card.add(Ui.label(title, theme.muted, Font.PLAIN, 12.5f), BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        card.add(note, BorderLayout.SOUTH);
        if (accent != null) {
            value.setForeground(accent);
        }
        return card;
    }

    private static JLabel statValue() {
        return Ui.label("0", Theme.current().text, Font.BOLD, 24f);
    }

    private static JLabel statNote() {
        return Ui.label(" ", Theme.current().muted, Font.PLAIN, 12f);
    }
}
