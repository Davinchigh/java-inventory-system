package com.benedict.inventory.ui;

import com.benedict.inventory.model.Product;
import com.benedict.inventory.service.Inventory.ReorderLine;
import com.benedict.inventory.service.Inventory;
import com.benedict.inventory.storage.InventoryStore;
import com.benedict.inventory.storage.ReorderReportWriter;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Main window: a header, four summary cards, the stock table with search and filters,
 * and a side panel with stock value by category and the latest movements.
 *
 * The window never edits a product itself. It asks {@link Inventory} to make the change,
 * then asks {@link InventoryStore} to save.
 */
public class InventoryApp extends JFrame {

    private static final String ALL_CATEGORIES = "All categories";

    private final Inventory inventory;
    private final InventoryStore store;
    private final Theme theme = Theme.current();

    private final ProductTableModel tableModel = new ProductTableModel();
    private final JTable table = new JTable(tableModel);
    private final JTextField searchField = new JTextField(24);
    private final JComboBox<String> categoryFilter = new JComboBox<>();
    private final JCheckBox lowStockOnly = new JCheckBox("Low stock only");

    private final JLabel statusLabel = new JLabel(" ");

    private final SummaryCards summaryCards = new SummaryCards();
    private final CategoryChart chart = new CategoryChart(Money::format);
    private final RecentMovements recent = new RecentMovements();

    private boolean refreshing;
    private JPanel filters;

    private final JButton editButton = new FlatButton("Edit", false);
    private final JButton stockInButton = new FlatButton("Stock in", false);
    private final JButton stockOutButton = new FlatButton("Stock out", false);
    private final JButton removeButton = new FlatButton("Remove", false);

    /**
     * Builds the window around an inventory that has already been loaded.
     * The store is used for autosave and for the folder shown in the status bar.
     */
    public InventoryApp(Inventory inventory, InventoryStore store) {
        super("Inventory");
        this.inventory = inventory;
        this.store = store;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1060, 620));
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(theme.background);
        setContentPane(root);

        root.add(buildHeader(), BorderLayout.NORTH);
        JPanel body = new JPanel(new BorderLayout(16, 0));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 20));
        JPanel main = new JPanel(new BorderLayout(0, 14));
        main.setOpaque(false);
        main.add(buildTop(), BorderLayout.NORTH);
        main.add(buildTable(), BorderLayout.CENTER);
        body.add(main, BorderLayout.CENTER);
        body.add(buildSide(), BorderLayout.EAST);
        root.add(body, BorderLayout.CENTER);
        root.add(buildStatusBar(), BorderLayout.SOUTH);
        bindKeys(root);

        refresh();
        updateButtons();
        pack();
        setSize(1320, 740);
        setLocationRelativeTo(null);
    }

    // ---- Layout ----

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(16, 20, 14, 20));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brand.setOpaque(false);
        brand.add(new Logo());
        JPanel words = new JPanel(new GridLayout(2, 1));
        words.setOpaque(false);
        words.add(Ui.label("Inventory", theme.text, Font.BOLD, 17f));
        words.add(Ui.label("Stock, reorders and history for a small shop", theme.muted, Font.PLAIN, 12.5f));
        brand.add(words);

        JButton reorder = new FlatButton("Reorder report", false);
        reorder.setToolTipText("Save a CSV of what to reorder and what it will cost (Ctrl+R)");
        reorder.addActionListener(e -> exportReorderPlan());
        JButton themeButton = new FlatButton(theme.dark ? "Light mode" : "Dark mode", false);
        themeButton.addActionListener(e -> switchTheme());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(reorder);
        right.add(themeButton);

        header.add(brand, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel buildTop() {
        JButton addButton = new FlatButton("+ Add product", true);
        JButton historyButton = new FlatButton("History", false);
        addButton.setToolTipText("Add a product (Ctrl+N)");
        stockInButton.setToolTipText("Record stock received (Ctrl+I)");
        stockOutButton.setToolTipText("Record stock sold or used (Ctrl+O)");
        removeButton.setToolTipText("Remove the selected product (Delete)");
        addButton.addActionListener(e -> addProduct());
        editButton.addActionListener(e -> editProduct());
        stockInButton.addActionListener(e -> changeStock(true));
        stockOutButton.addActionListener(e -> changeStock(false));
        removeButton.addActionListener(e -> removeProduct());
        historyButton.addActionListener(e -> HistoryDialog.show(this, inventory));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        for (JButton button : new JButton[]{addButton, editButton, stockInButton, stockOutButton, removeButton, historyButton}) {
            actions.add(button);
        }

        searchField.putClientProperty("JTextField.placeholderText", "Search SKU, name or category");
        searchField.setToolTipText("Search by SKU, name or category (Ctrl+F)");
        searchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(theme.line), BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refresh(); }
            public void removeUpdate(DocumentEvent e) { refresh(); }
            public void changedUpdate(DocumentEvent e) { refresh(); }
        });
        categoryFilter.addActionListener(e -> refresh());
        lowStockOnly.setOpaque(false);
        lowStockOnly.addActionListener(e -> refresh());

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.setOpaque(false);
        filters.add(Ui.label("Search", theme.muted, Font.PLAIN, 13f));
        filters.add(searchField);
        filters.add(categoryFilter);
        filters.add(lowStockOnly);

        this.filters = filters;

        JPanel top = new JPanel(new BorderLayout(0, 14));
        top.setOpaque(false);
        top.add(summaryCards, BorderLayout.NORTH);
        top.add(actions, BorderLayout.SOUTH);
        return top;
    }

    private JComponent buildTable() {
        table.setRowHeight(38);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setBackground(theme.surface);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 34));
        table.getTableHeader().setDefaultRenderer(new HeaderRenderer());
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    editProduct();
                }
            }
        });

        CellRenderer cell = new CellRenderer(Money::format);
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(cell);
        }
        table.getColumnModel().getColumn(3).setCellRenderer(new StockBarRenderer());
        table.getColumnModel().getColumn(7).setCellRenderer(new StatusPillRenderer());
        int[] widths = {84, 190, 96, 104, 84, 108, 118, 118};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(theme.surface);
        Card card = new Card(new BorderLayout(0, 8), 16);
        card.setBorder(BorderFactory.createEmptyBorder(12, 6, 9, 6));
        filters.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));
        card.add(filters, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private JComponent buildSide() {
        JPanel side = new JPanel();
        side.setOpaque(false);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setPreferredSize(new Dimension(290, 0));

        Card value = new Card(new BorderLayout(0, 12), 16);
        value.add(Ui.label("Stock value by category", theme.text, Font.BOLD, 14f), BorderLayout.NORTH);
        value.add(chart, BorderLayout.CENTER);
        value.setAlignmentX(Component.LEFT_ALIGNMENT);

        Card moves = new Card(new BorderLayout(0, 10), 16);
        moves.add(Ui.label("Latest movements", theme.text, Font.BOLD, 14f), BorderLayout.NORTH);
        moves.add(recent, BorderLayout.CENTER);
        moves.setAlignmentX(Component.LEFT_ALIGNMENT);

        side.add(value);
        side.add(Box.createVerticalStrut(12));
        side.add(moves);
        side.add(Box.createVerticalGlue());
        return side;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder(10, 20, 12, 20));
        statusLabel.setForeground(theme.text);
        bar.add(statusLabel, BorderLayout.WEST);
        JLabel saved = Ui.label("Saved automatically to " + store.folder(), theme.muted, Font.PLAIN, 12f);
        bar.add(saved, BorderLayout.EAST);
        return bar;
    }

    private void bindKeys(JComponent root) {
        int menu = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        bind(root, KeyStroke.getKeyStroke(KeyEvent.VK_N, menu), "add", this::addProduct);
        bind(root, KeyStroke.getKeyStroke(KeyEvent.VK_F, menu), "find", searchField::requestFocusInWindow);
        bind(root, KeyStroke.getKeyStroke(KeyEvent.VK_I, menu), "in", () -> changeStock(true));
        bind(root, KeyStroke.getKeyStroke(KeyEvent.VK_O, menu), "out", () -> changeStock(false));
        bind(root, KeyStroke.getKeyStroke(KeyEvent.VK_R, menu), "reorder", this::exportReorderPlan);
        bind(table, KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "remove", this::removeProduct);
        bind(table, KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "edit", this::editProduct);
    }

    private static void bind(JComponent component, KeyStroke key, String name, Runnable action) {
        component.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(key, name);
        component.getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    // ---- Actions ----

    private void addProduct() {
        ProductDialog.showAdd(this, inventory.categories()).ifPresent(values -> attempt(() -> {
            inventory.addProduct(new Product(values.sku(), values.name(), values.category(),
                    values.quantity(), values.reorderLevel(), values.unitPrice()));
            return "Added " + values.name() + ".";
        }));
    }

    private void editProduct() {
        Product product = selected();
        if (product == null) {
            return;
        }
        ProductDialog.showEdit(this, inventory.categories(), product).ifPresent(values -> attempt(() -> {
            inventory.updateDetails(product.getSku(), values.name(), values.category(),
                    values.reorderLevel(), values.unitPrice());
            return "Updated " + values.name() + ".";
        }));
    }

    private void changeStock(boolean incoming) {
        Product product = selected();
        if (product == null) {
            return;
        }
        StockChangeDialog.show(this, product, incoming).ifPresent(result -> attempt(() -> {
            if (incoming) {
                inventory.stockIn(product.getSku(), result.quantity(), result.note());
                return "Received " + result.quantity() + " × " + product.getName() + ".";
            }
            inventory.stockOut(product.getSku(), result.quantity(), result.note());
            return product.isLowStock()
                    ? "Issued " + result.quantity() + " × " + product.getName() + ". Stock is now low, time to reorder."
                    : "Issued " + result.quantity() + " × " + product.getName() + ".";
        }));
    }

    private void removeProduct() {
        Product product = selected();
        if (product == null) {
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "Remove " + product.getName() + " (" + product.getSku() + ") from the inventory?\nIts history is kept.",
                "Remove product", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice == JOptionPane.OK_OPTION) {
            attempt(() -> {
                inventory.removeProduct(product.getSku());
                return "Removed " + product.getName() + ".";
            });
        }
    }

    private void exportReorderPlan() {
        List<ReorderLine> plan = inventory.reorderPlan();
        if (plan.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nothing needs reordering right now.", "Reorder report",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        BigDecimal total = plan.stream().map(ReorderLine::cost).reduce(BigDecimal.ZERO, BigDecimal::add);
        JFileChooser chooser = new JFileChooser(store.folder().toFile());
        chooser.setDialogTitle("Save reorder report");
        chooser.setSelectedFile(new File("reorder-" + LocalDate.now() + ".csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            ReorderReportWriter.write(chooser.getSelectedFile().toPath(), plan);
            statusLabel.setText("Saved a reorder report: " + plan.size() + " products, about " + Money.format(total) + ".");
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Couldn't save the report:\n" + e.getMessage(), "Save failed",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void switchTheme() {
        Theme.toggle();
        Rectangle bounds = getBounds();
        InventoryApp fresh = new InventoryApp(inventory, store);
        fresh.setBounds(bounds);
        fresh.setVisible(true);
        dispose();
    }

    /** Runs a change, saves, refreshes the view and reports the result or the error. */
    private void attempt(Action action) {
        try {
            String message = action.run();
            store.save(inventory);
            refresh();
            statusLabel.setText(message);
        } catch (IllegalArgumentException | IllegalStateException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Can't do that", JOptionPane.WARNING_MESSAGE);
        } catch (IOException e) {
            refresh();
            JOptionPane.showMessageDialog(this, "The change was made but couldn't be saved:\n" + e.getMessage(),
                    "Save failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    @FunctionalInterface
    private interface Action {
        String run() throws IOException;
    }

    // ---- View updates ----

    private void refresh() {
        if (refreshing) {
            return; // changing the category list fires events; ignore those
        }
        refreshing = true;
        try {
            refreshView();
        } finally {
            refreshing = false;
        }
    }

    private void refreshView() {
        String keepSku = selected() == null ? null : selected().getSku();

        Object chosen = categoryFilter.getSelectedItem();
        List<String> categories = inventory.categories();
        categoryFilter.removeAllItems();
        categoryFilter.addItem(ALL_CATEGORIES);
        categories.forEach(categoryFilter::addItem);
        categoryFilter.setSelectedItem(chosen != null && categories.contains(chosen) ? chosen : ALL_CATEGORIES);

        String category = Objects.toString(categoryFilter.getSelectedItem(), ALL_CATEGORIES);
        String categoryQuery = ALL_CATEGORIES.equals(category) ? null : category;
        tableModel.setRows(inventory.matching(searchField.getText(), categoryQuery, lowStockOnly.isSelected()));

        if (keepSku != null) {
            for (int i = 0; i < table.getRowCount(); i++) {
                if (tableModel.rowAt(table.convertRowIndexToModel(i)).getSku().equals(keepSku)) {
                    table.setRowSelectionInterval(i, i);
                    break;
                }
            }
        }

        summaryCards.refresh(inventory);
        chart.setData(inventory.valueByCategory());
        recent.refresh(inventory);
    }

    private void updateButtons() {
        boolean hasSelection = table.getSelectedRow() >= 0;
        editButton.setEnabled(hasSelection);
        stockInButton.setEnabled(hasSelection);
        stockOutButton.setEnabled(hasSelection);
        removeButton.setEnabled(hasSelection);
    }

    private Product selected() {
        int viewRow = table.getSelectedRow();
        return viewRow < 0 ? null : tableModel.rowAt(table.convertRowIndexToModel(viewRow));
    }

}
