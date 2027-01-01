package com.benedict.inventory.ui;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Formats money as Ghana cedis.
 *
 * Every screen uses this so prices, totals and the category chart all look the same.
 */
final class Money {

    private static final NumberFormat AMOUNT = amountFormat();

    private Money() {
    }

    static String format(BigDecimal amount) {
        return "GH₵ " + AMOUNT.format(amount);
    }

    private static NumberFormat amountFormat() {
        NumberFormat format = NumberFormat.getNumberInstance(Locale.UK);
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return format;
    }
}
