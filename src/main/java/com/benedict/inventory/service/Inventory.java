package com.benedict.inventory.service;

import com.benedict.inventory.model.Product;
import com.benedict.inventory.model.StockMovement;
import com.benedict.inventory.model.StockMovement.Type;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * The stock list and every rule about changing it.
 *
 * The UI and the storage layer only talk to this class, so all validation lives in one place
 * and every change is recorded as a {@link StockMovement}.
 */
public class Inventory {

    private final Map<String, Product> products = new LinkedHashMap<>();
    private final List<StockMovement> history = new ArrayList<>();
    private final Clock clock;

    /** Uses the system clock for movement timestamps. */
    public Inventory() {
        this(Clock.systemDefaultZone());
    }

    /**
     * Uses the given clock for movement timestamps.
     * Tests pass a fixed clock so history times stay predictable.
     */
    public Inventory(Clock clock) {
        this.clock = clock;
    }

    /**
     * Adds a new product and records its opening stock.
     * A SKU that is already in the list is refused so two rows cannot share an identity.
     */
    public Product addProduct(Product product) {
        if (products.containsKey(product.getSku())) {
            throw new IllegalArgumentException("A product with SKU " + product.getSku() + " already exists.");
        }
        products.put(product.getSku(), product);
        record(product, Type.ADDED, product.getQuantity(), "Opening stock");
        return product;
    }

    /**
     * Updates the details that are allowed to change after a product is added.
     * Quantity is left alone: stock in and stock out are the only ways to change it.
     */
    public void updateDetails(String sku, String name, String category, int reorderLevel, BigDecimal unitPrice) {
        Product product = require(sku);
        product.setName(name);
        product.setCategory(category);
        product.setReorderLevel(reorderLevel);
        product.setUnitPrice(unitPrice);
    }

    /**
     * Records stock that has arrived.
     * The product's own checks refuse a zero or negative amount.
     */
    public void stockIn(String sku, int amount, String note) {
        Product product = require(sku);
        product.addStock(amount);
        record(product, Type.STOCK_IN, amount, note);
    }

    /**
     * Records stock that has been sold or used.
     * If there is not enough on the shelf, the product is left unchanged and nothing is recorded.
     */
    public void stockOut(String sku, int amount, String note) {
        Product product = require(sku);
        product.removeStock(amount);
        record(product, Type.STOCK_OUT, -amount, note);
    }

    /**
     * Removes a product from the list.
     * The history keeps the removal, so the movement log still explains where the stock went.
     */
    public void removeProduct(String sku) {
        Product product = require(sku);
        products.remove(product.getSku());
        record(product, Type.REMOVED, -product.getQuantity(), "Removed from inventory");
    }

    /**
     * Finds a product by SKU, ignoring case and surrounding spaces.
     * An unknown or blank SKU returns empty rather than throwing, so callers can decide what to do.
     */
    public Optional<Product> find(String sku) {
        return sku == null ? Optional.empty() : Optional.ofNullable(products.get(sku.trim().toUpperCase()));
    }

    /**
     * Every product, in the order they were added.
     * The returned list is a copy, so callers cannot add or remove products behind this class's back.
     */
    public List<Product> all() {
        return List.copyOf(products.values());
    }

    /**
     * Matches the query against SKU, name and category, ignoring case.
     * A blank query returns everything, which is what the search box does when it is cleared.
     */
    public List<Product> search(String query) {
        if (query == null || query.isBlank()) {
            return all();
        }
        String q = query.trim().toLowerCase(Locale.ROOT);
        return products.values().stream()
                .filter(p -> matchesQuery(p, q))
                .toList();
    }

    /**
     * Products the table should show for the current search box, category list and low-stock tick.
     * A null or blank category means every category. Combining the filters here keeps that rule
     * out of the window, so the table and any later screen would agree.
     */
    public List<Product> matching(String query, String category, boolean lowStockOnly) {
        return search(query).stream()
                .filter(p -> category == null || category.isBlank() || p.getCategory().equalsIgnoreCase(category))
                .filter(p -> !lowStockOnly || p.isLowStock())
                .toList();
    }

    /**
     * Products at or below their reorder level, the emptiest first.
     * The reorder plan walks this list, so the emptiest shelves are ordered first.
     */
    public List<Product> lowStock() {
        return products.values().stream()
                .filter(Product::isLowStock)
                .sorted(Comparator.comparingInt(Product::getQuantity))
                .toList();
    }

    /**
     * Distinct category names, sorted without regard to case.
     * The filter drop-down uses this so the same category is not listed twice.
     */
    public List<String> categories() {
        TreeSet<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        products.values().forEach(p -> names.add(p.getCategory()));
        return List.copyOf(names);
    }

    /** The value of every unit currently in stock, at current unit prices. */
    public BigDecimal totalValue() {
        return products.values().stream().map(Product::stockValue).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** How many units are in stock across every product. */
    public int totalUnits() {
        return products.values().stream().mapToInt(Product::getQuantity).sum();
    }

    /**
     * Stock value per category, largest first.
     * Categories that differ only in case are added together, matching how the filter treats them.
     */
    public Map<String, BigDecimal> valueByCategory() {
        Map<String, BigDecimal> totals = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        products.values().forEach(p -> totals.merge(p.getCategory(), p.stockValue(), BigDecimal::add));
        Map<String, BigDecimal> sorted = new LinkedHashMap<>();
        totals.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .forEach(e -> sorted.put(e.getKey(), e.getValue()));
        return sorted;
    }

    /**
     * What to reorder: every low stock product, with enough to bring it back up to twice its
     * reorder level (at least one), and what that will cost at the current unit price.
     */
    public List<ReorderLine> reorderPlan() {
        return lowStock().stream().map(p -> {
            int target = Math.max(p.getReorderLevel() * 2, 1);
            int quantity = Math.max(target - p.getQuantity(), 1);
            return new ReorderLine(p, quantity, p.getUnitPrice().multiply(BigDecimal.valueOf(quantity)));
        }).toList();
    }

    /**
     * One line of a reorder plan.
     * Kept here for this step so existing callers still compile; the next change moves it to the model.
     */
    public record ReorderLine(Product product, int quantity, BigDecimal cost) {
    }

    /**
     * Every recorded movement, oldest first.
     * The list cannot be modified by the caller, so history stays append-only.
     */
    public List<StockMovement> history() {
        return Collections.unmodifiableList(history);
    }

    /**
     * Replaces the stock list and history with previously saved data.
     * No new movements are recorded, because loading a file is not a stock change.
     */
    public void restore(InventorySnapshot snapshot) {
        products.clear();
        history.clear();
        snapshot.products().forEach(p -> products.put(p.getSku(), p));
        history.addAll(snapshot.history());
    }

    /**
     * Replaces the stock list and history with previously saved data.
     * Kept so existing callers that already have two lists can still restore.
     */
    public void restore(List<Product> savedProducts, List<StockMovement> savedHistory) {
        restore(new InventorySnapshot(savedProducts, savedHistory));
    }

    private Product require(String sku) {
        return find(sku).orElseThrow(() -> new IllegalArgumentException("No product with SKU " + sku + "."));
    }

    private void record(Product product, Type type, int change, String note) {
        int balance = type == Type.REMOVED ? 0 : product.getQuantity();
        String cleanNote = note == null ? "" : note.trim();
        history.add(new StockMovement(LocalDateTime.now(clock), product.getSku(), type, change, balance, cleanNote));
    }

    private static boolean matchesQuery(Product product, String query) {
        return product.getSku().toLowerCase(Locale.ROOT).contains(query)
                || product.getName().toLowerCase(Locale.ROOT).contains(query)
                || product.getCategory().toLowerCase(Locale.ROOT).contains(query);
    }
}
