package com.benedict.inventory.model;

import java.math.BigDecimal;

/**
 * One product on a reorder plan: how many to buy, and what that costs at the current unit price.
 *
 * The service builds these. Storage writes them to the reorder CSV. The window only displays them.
 *
 * @param product  the low stock product
 * @param quantity how many units to order
 * @param cost     {@code quantity} multiplied by the current unit price
 */
public record ReorderLine(Product product, int quantity, BigDecimal cost) {
}
