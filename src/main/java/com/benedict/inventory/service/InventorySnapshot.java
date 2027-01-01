package com.benedict.inventory.service;

import com.benedict.inventory.model.Product;
import com.benedict.inventory.model.StockMovement;

import java.util.List;
import java.util.Objects;

/**
 * Products and history as they were saved.
 *
 * Storage builds one of these when it reads the CSV files. {@link Inventory#restore(InventorySnapshot)}
 * then puts the data back without recording new movements.
 */
public record InventorySnapshot(List<Product> products, List<StockMovement> history) {

    public InventorySnapshot {
        Objects.requireNonNull(products, "Products are required.");
        Objects.requireNonNull(history, "History is required.");
        products = List.copyOf(products);
        history = List.copyOf(history);
    }
}
