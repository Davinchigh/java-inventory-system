package com.benedict.inventory.ui;

import com.benedict.inventory.model.Product;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.Component;
import java.awt.GridLayout;
import java.util.Optional;

/**
 * Asks for a quantity and a note when stock comes in or goes out.
 *
 * The dialog only collects values. {@link InventoryApp} is what calls the service.
 */
final class StockChangeDialog {

    record Result(int quantity, String note) {
    }

    private StockChangeDialog() {
    }

    static Optional<Result> show(Component owner, Product product, boolean incoming) {
        JSpinner amount = new JSpinner(new SpinnerNumberModel(1, 1, 1_000_000, 1));
        JTextField note = new JTextField(incoming ? "Delivery" : "Sale", 20);
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 4));
        form.add(new JLabel(product.getName() + ", currently " + product.getQuantity() + " in stock"));
        form.add(new JLabel(incoming ? "Quantity received" : "Quantity issued"));
        form.add(amount);
        form.add(new JLabel("Note"));
        form.add(note);

        int choice = JOptionPane.showConfirmDialog(owner, form, incoming ? "Stock in" : "Stock out",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return Optional.empty();
        }
        return Optional.of(new Result((Integer) amount.getValue(), note.getText()));
    }
}
