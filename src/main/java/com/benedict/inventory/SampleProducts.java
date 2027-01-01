package com.benedict.inventory;

import com.benedict.inventory.model.Product;
import com.benedict.inventory.service.Inventory;

import java.math.BigDecimal;

/**
 * A small stationery shop used on first launch, so the window is not empty.
 *
 * Kept out of {@link Main} so starting the app and filling sample data stay separate jobs.
 */
final class SampleProducts {

    private SampleProducts() {
    }

    static void addTo(Inventory inventory) {
        Object[][] samples = {
                {"STA-001", "A4 exercise book, 80 pages", "Stationery", 140, 40, "6.50"},
                {"STA-002", "Blue ballpoint pens (pack of 10)", "Stationery", 35, 20, "18.00"},
                {"STA-003", "Mathematical set", "Stationery", 12, 15, "25.00"},
                {"STA-004", "Scientific calculator", "Electronics", 8, 5, "185.00"},
                {"ELE-001", "USB flash drive 32GB", "Electronics", 22, 10, "75.00"},
                {"ELE-002", "Extension cord, 4 way", "Electronics", 0, 4, "95.00"},
                {"PRT-001", "A4 printing paper (ream)", "Printing", 30, 12, "65.00"},
                {"PRT-002", "Black toner cartridge", "Printing", 3, 3, "420.00"},
        };
        for (Object[] sample : samples) {
            inventory.addProduct(new Product(
                    (String) sample[0],
                    (String) sample[1],
                    (String) sample[2],
                    (Integer) sample[3],
                    (Integer) sample[4],
                    new BigDecimal((String) sample[5])));
        }
    }
}
