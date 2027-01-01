package com.benedict.inventory.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * A product held in stock.
 *
 * The SKU is the product's identity: two products with the same SKU are the same product.
 * Quantity can only change through {@link #addStock(int)} and {@link #removeStock(int)},
 * so stock can never go negative.
 */
public class Product {

    private final String sku;
    private String name;
    private String category;
    private int quantity;
    private int reorderLevel;
    private BigDecimal unitPrice;

    /**
     * Creates a product after checking every field.
     * The SKU is stored in upper case so lookups do not depend on how it was typed.
     */
    public Product(String sku, String name, String category, int quantity, int reorderLevel, BigDecimal unitPrice) {
        this.sku = requireText(sku, "SKU").toUpperCase();
        setName(name);
        setCategory(category);
        if (quantity < 0) {
            throw new IllegalArgumentException("Quantity can't be negative.");
        }
        this.quantity = quantity;
        setReorderLevel(reorderLevel);
        setUnitPrice(unitPrice);
    }

    /**
     * Adds stock that has arrived.
     * The amount must be more than zero so a mistaken click cannot silently do nothing.
     */
    public void addStock(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount to add must be more than zero.");
        }
        quantity += amount;
    }

    /**
     * Removes stock that has been sold or used.
     * Refuses to go below zero, which is why quantity has no public setter.
     */
    public void removeStock(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount to remove must be more than zero.");
        }
        if (amount > quantity) {
            throw new IllegalStateException(
                    "Only " + quantity + " of " + name + " in stock, can't remove " + amount + ".");
        }
        quantity -= amount;
    }

    /**
     * True when stock has fallen to or below the reorder level.
     * The window and the reorder plan both use this so they agree on what "low" means.
     */
    public boolean isLowStock() {
        return quantity <= reorderLevel;
    }

    /**
     * Quantity multiplied by unit price.
     * Totals and the category chart add these values rather than recalculating from scratch.
     */
    public BigDecimal stockValue() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    /** The SKU, always upper case. */
    public String getSku() {
        return sku;
    }

    /** The display name. */
    public String getName() {
        return name;
    }

    /**
     * Changes the display name.
     * A blank name is refused so the table never shows an empty row title.
     */
    public void setName(String name) {
        this.name = requireText(name, "Name");
    }

    /** The category used for filters and the value chart. */
    public String getCategory() {
        return category;
    }

    /**
     * Changes the category.
     * A blank category becomes {@code General} so every product still has a group.
     */
    public void setCategory(String category) {
        this.category = (category == null || category.isBlank()) ? "General" : category.trim();
    }

    /** How many units are on the shelf right now. */
    public int getQuantity() {
        return quantity;
    }

    /** The quantity at which this product should be reordered. */
    public int getReorderLevel() {
        return reorderLevel;
    }

    /**
     * Changes the reorder level.
     * A negative level would make the low-stock check meaningless, so it is refused.
     */
    public void setReorderLevel(int reorderLevel) {
        if (reorderLevel < 0) {
            throw new IllegalArgumentException("Reorder level can't be negative.");
        }
        this.reorderLevel = reorderLevel;
    }

    /** The price of one unit, always two decimal places. */
    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    /**
     * Changes the unit price.
     * The value is rounded to two decimal places so money stays consistent in totals and CSV files.
     */
    public void setUnitPrice(BigDecimal unitPrice) {
        Objects.requireNonNull(unitPrice, "Unit price is required.");
        if (unitPrice.signum() < 0) {
            throw new IllegalArgumentException("Unit price can't be negative.");
        }
        this.unitPrice = unitPrice.setScale(2, RoundingMode.HALF_UP);
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required.");
        }
        return value.trim();
    }

    /** Two products are the same when they share a SKU, whatever their other fields. */
    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Product other && sku.equals(other.sku));
    }

    /** Hash based on SKU, matching {@link #equals(Object)}. */
    @Override
    public int hashCode() {
        return sku.hashCode();
    }

    /** A short label for logs and debugging: SKU, name and quantity. */
    @Override
    public String toString() {
        return sku + " " + name + " (" + quantity + ")";
    }
}
