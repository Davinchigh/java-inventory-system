package com.benedict.inventory.storage;

import com.benedict.inventory.model.Product;
import com.benedict.inventory.model.StockMovement;
import com.benedict.inventory.service.Inventory;
import com.benedict.inventory.service.InventorySnapshot;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Saves the inventory as two CSV files so the data opens in Excel too:
 * products.csv and history.csv in the given folder.
 *
 * Writes go to a temporary file first and are then moved into place,
 * so a crash halfway through a save can't leave a half-written file.
 */
public class CsvInventoryStore implements InventoryStore {

    private static final String PRODUCTS_HEADER = "sku,name,category,quantity,reorder_level,unit_price";
    private static final String HISTORY_HEADER = "time,sku,type,change,balance_after,note";

    private final Path productsFile;
    private final Path historyFile;

    /**
     * Stores files in {@code folder}. The folder is created on the first save if it is missing.
     */
    public CsvInventoryStore(Path folder) {
        this.productsFile = folder.resolve("products.csv");
        this.historyFile = folder.resolve("history.csv");
    }

    /** The folder that holds products.csv and history.csv. */
    @Override
    public Path folder() {
        return productsFile.getParent();
    }

    /** True when products.csv already exists, which is how a first launch is detected. */
    @Override
    public boolean exists() {
        return Files.exists(productsFile);
    }

    /**
     * Reads both CSV files and restores them into {@code inventory}.
     * A bad row is reported with its file name and line number so the user can fix the file.
     */
    @Override
    public void load(Inventory inventory) throws IOException {
        inventory.restore(new InventorySnapshot(readProducts(), readHistory()));
    }

    /**
     * Writes the current products and history.
     * Both files are replaced, so a product that was removed disappears from products.csv
     * while its movements stay in history.csv.
     */
    @Override
    public void save(Inventory inventory) throws IOException {
        Files.createDirectories(folder());
        writeSafely(productsFile, productLines(inventory));
        writeSafely(historyFile, historyLines(inventory));
    }

    private List<Product> readProducts() throws IOException {
        List<Product> products = new ArrayList<>();
        if (!Files.exists(productsFile)) {
            return products;
        }
        List<String> lines = Files.readAllLines(productsFile, StandardCharsets.UTF_8);
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }
            List<String> fields = Csv.parseLine(lines.get(i));
            try {
                products.add(new Product(fields.get(0), fields.get(1), fields.get(2),
                        Integer.parseInt(fields.get(3)), Integer.parseInt(fields.get(4)),
                        new BigDecimal(fields.get(5))));
            } catch (RuntimeException e) {
                throw new IOException("products.csv line " + (i + 1) + " couldn't be read: " + e.getMessage(), e);
            }
        }
        return products;
    }

    private List<StockMovement> readHistory() throws IOException {
        List<StockMovement> history = new ArrayList<>();
        if (!Files.exists(historyFile)) {
            return history;
        }
        List<String> lines = Files.readAllLines(historyFile, StandardCharsets.UTF_8);
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }
            List<String> fields = Csv.parseLine(lines.get(i));
            try {
                history.add(new StockMovement(LocalDateTime.parse(fields.get(0)), fields.get(1),
                        StockMovement.Type.valueOf(fields.get(2)), Integer.parseInt(fields.get(3)),
                        Integer.parseInt(fields.get(4)), fields.size() > 5 ? fields.get(5) : ""));
            } catch (RuntimeException e) {
                throw new IOException("history.csv line " + (i + 1) + " couldn't be read: " + e.getMessage(), e);
            }
        }
        return history;
    }

    private static List<String> productLines(Inventory inventory) {
        List<String> lines = new ArrayList<>();
        lines.add(PRODUCTS_HEADER);
        for (Product product : inventory.all()) {
            lines.add(Csv.joinLine(List.of(
                    product.getSku(),
                    product.getName(),
                    product.getCategory(),
                    String.valueOf(product.getQuantity()),
                    String.valueOf(product.getReorderLevel()),
                    product.getUnitPrice().toPlainString())));
        }
        return lines;
    }

    private static List<String> historyLines(Inventory inventory) {
        List<String> lines = new ArrayList<>();
        lines.add(HISTORY_HEADER);
        for (StockMovement movement : inventory.history()) {
            lines.add(Csv.joinLine(List.of(
                    movement.time().toString(),
                    movement.sku(),
                    movement.type().name(),
                    String.valueOf(movement.change()),
                    String.valueOf(movement.balanceAfter()),
                    movement.note())));
        }
        return lines;
    }

    private static void writeSafely(Path target, List<String> lines) throws IOException {
        Path temp = target.resolveSibling(target.getFileName() + ".tmp");
        Files.write(temp, lines, StandardCharsets.UTF_8);
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /**
     * Writes a reorder plan as a CSV a supplier or a spreadsheet can read.
     * Kept so existing callers still compile while the writer moves to its own class.
     */
    public static void writeReorderPlan(Path file, List<Inventory.ReorderLine> plan) throws IOException {
        ReorderReportWriter.write(file, plan);
    }
}
