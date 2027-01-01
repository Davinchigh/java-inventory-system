package com.benedict.inventory;

import com.benedict.inventory.service.Inventory;
import com.benedict.inventory.storage.CsvInventoryStore;
import com.benedict.inventory.storage.InventoryStore;
import com.benedict.inventory.ui.InventoryApp;
import com.benedict.inventory.ui.Theme;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Starts the app. Data is kept in ./data next to where you run it,
 * or in the folder passed as the first argument.
 */
public final class Main {

    private Main() {
    }

    /**
     * Loads the saved inventory, or seeds sample products on first launch, then opens the window.
     * A load failure is shown and the window is not opened, so the user does not edit empty data
     * over a file that could not be read.
     */
    public static void main(String[] args) {
        Path dataFolder = Path.of(args.length > 0 ? args[0] : "data");
        Inventory inventory = new Inventory();
        InventoryStore store = new CsvInventoryStore(dataFolder);

        try {
            if (store.exists()) {
                store.load(inventory);
            } else {
                SampleProducts.addTo(inventory);
                store.save(inventory);
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(null, "Couldn't open the saved inventory:\n" + e.getMessage(),
                    "Inventory", JOptionPane.ERROR_MESSAGE);
            return;
        }

        SwingUtilities.invokeLater(() -> {
            useLook();
            new InventoryApp(inventory, store).setVisible(true);
        });
    }

    /**
     * The app draws its own look on top of Swing's cross-platform one, so it looks the same on
     * Windows, macOS and Linux. Start with -Dinventory.theme=dark or =light to override the saved theme.
     */
    private static void useLook() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // The default Swing look is fine if this fails.
        }
        String forced = System.getProperty("inventory.theme");
        if (forced != null) {
            Theme.force(forced.equalsIgnoreCase("dark"));
        } else {
            Theme.apply();
        }
    }
}
