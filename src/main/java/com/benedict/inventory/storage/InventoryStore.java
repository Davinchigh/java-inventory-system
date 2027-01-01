package com.benedict.inventory.storage;

import com.benedict.inventory.service.Inventory;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Loads and saves an {@link Inventory}.
 *
 * The window depends on this contract rather than on CSV files, so a later store
 * could use another format without changing the screens.
 */
public interface InventoryStore {

    /** The folder this store reads and writes. */
    Path folder();

    /** True when a saved inventory is already present. */
    boolean exists();

    /**
     * Reads saved products and history into {@code inventory}.
     * A missing or unreadable file is reported as an {@link IOException}.
     */
    void load(Inventory inventory) throws IOException;

    /**
     * Writes the current products and history.
     * Callers save after every successful change so a crash loses as little as possible.
     */
    void save(Inventory inventory) throws IOException;
}
