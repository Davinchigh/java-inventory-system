package com.benedict.inventory.storage;

import com.benedict.inventory.model.Product;
import com.benedict.inventory.service.Inventory.ReorderLine;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Writes a reorder plan as a CSV a supplier or a spreadsheet can read.
 *
 * This is a one-off report, not the live inventory, so it does not go through {@link InventoryStore}.
 */
public final class ReorderReportWriter {

    private ReorderReportWriter() {
    }

    /**
     * Writes {@code plan} to {@code file}, with a header and a total cost on the last line.
     * Names that contain commas are quoted so the columns stay aligned in Excel.
     */
    public static void write(Path file, List<ReorderLine> plan) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(Csv.joinLine(List.of(
                "SKU", "Product", "Category", "In stock", "Reorder at", "Order", "Unit price", "Cost")));
        BigDecimal total = BigDecimal.ZERO;
        for (ReorderLine line : plan) {
            Product product = line.product();
            lines.add(Csv.joinLine(List.of(
                    product.getSku(),
                    product.getName(),
                    product.getCategory(),
                    String.valueOf(product.getQuantity()),
                    String.valueOf(product.getReorderLevel()),
                    String.valueOf(line.quantity()),
                    product.getUnitPrice().toPlainString(),
                    line.cost().toPlainString())));
            total = total.add(line.cost());
        }
        lines.add(Csv.joinLine(List.of("", "Total", "", "", "", "", "", total.toPlainString())));
        Files.write(file, lines, StandardCharsets.UTF_8);
    }
}
