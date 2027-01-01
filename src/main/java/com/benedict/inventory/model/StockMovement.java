package com.benedict.inventory.model;

import java.time.LocalDateTime;

/**
 * One change to a product's stock, kept so there is a history of what came in and went out.
 *
 * @param time         when the change was recorded
 * @param sku          the product that changed
 * @param type         what kind of change this was
 * @param change       positive for stock received, negative for stock issued
 * @param balanceAfter quantity left after the change, or zero if the product was removed
 * @param note         optional free text, such as "Delivery" or "Sale"
 */
public record StockMovement(LocalDateTime time, String sku, Type type, int change, int balanceAfter, String note) {

    /**
     * The kinds of change the history can record.
     * The label is what the window shows; the enum name is what the CSV file stores.
     */
    public enum Type {
        ADDED("New product"),
        STOCK_IN("Stock in"),
        STOCK_OUT("Stock out"),
        REMOVED("Product removed");

        private final String label;

        Type(String label) {
            this.label = label;
        }

        /** The wording shown in the history table and the latest-movements panel. */
        public String label() {
            return label;
        }
    }
}
