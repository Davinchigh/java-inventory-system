package com.benedict.inventory.ui;

import com.benedict.inventory.model.Product;

import javax.swing.table.AbstractTableModel;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Shows a list of products as table rows.
 *
 * The table asks this model for cell values. Filtering happens in {@link com.benedict.inventory.service.Inventory}
 * before the rows are set.
 */
class ProductTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "SKU", "Name", "Category", "In stock", "Reorder at", "Unit price", "Stock value", "Status"
    };

    private List<Product> rows = new ArrayList<>();

    void setRows(List<Product> products) {
        this.rows = new ArrayList<>(products);
        fireTableDataChanged();
    }

    Product rowAt(int row) {
        return rows.get(row);
    }

    /** How many products are currently shown. */
    @Override
    public int getRowCount() {
        return rows.size();
    }

    /** How many columns the stock table has. */
    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    /** The heading for one column. */
    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    /**
     * The type of one column, so the sorter can order numbers and prices correctly.
     */
    @Override
    public Class<?> getColumnClass(int column) {
        return switch (column) {
            case 3, 4 -> Integer.class;
            case 5, 6 -> BigDecimal.class;
            default -> String.class;
        };
    }

    /**
     * The value shown in one cell.
     * Status text here is the plain wording; the coloured pill is drawn by the table renderer.
     */
    @Override
    public Object getValueAt(int row, int column) {
        Product product = rows.get(row);
        return switch (column) {
            case 0 -> product.getSku();
            case 1 -> product.getName();
            case 2 -> product.getCategory();
            case 3 -> product.getQuantity();
            case 4 -> product.getReorderLevel();
            case 5 -> product.getUnitPrice();
            case 6 -> product.stockValue();
            case 7 -> product.getQuantity() == 0 ? "Out of stock" : product.isLowStock() ? "Low stock" : "OK";
            default -> "";
        };
    }
}
