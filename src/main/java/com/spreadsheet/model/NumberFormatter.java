package com.spreadsheet.model;

import java.math.BigDecimal;
import java.util.OptionalDouble;
import java.util.regex.Pattern;

/**
 * Utility methods for strict finite numeric parsing and clean display formatting.
 */
public final class NumberFormatter {

    private static final Pattern NUMERIC_PATTERN =
            Pattern.compile("^[+-]?(?:\\d+(?:\\.\\d*)?|\\.\\d+)$");

    private NumberFormatter() {
    }

    /**
     * Attempts to parse a string as a finite number without accepting NaN, Infinity, or type suffixes.
     */
    public static OptionalDouble tryParse(String text) {
        if (text == null) {
            return OptionalDouble.empty();
        }
        String trimmed = text.trim();
        if (trimmed.isEmpty() || !NUMERIC_PATTERN.matcher(trimmed).matches()) {
            return OptionalDouble.empty();
        }
        try {
            double parsed = Double.parseDouble(trimmed);
            if (!Double.isFinite(parsed)) {
                return OptionalDouble.empty();
            }
            return OptionalDouble.of(normalizeZero(parsed));
        } catch (NumberFormatException e) {
            return OptionalDouble.empty();
        }
    }

    /**
     * Formats a finite number cleanly, omitting ".0" for whole numbers and normalizing negative zero.
     */
    public static String format(double value) {
        double normalized = normalizeZero(value);
        if (!Double.isFinite(normalized)) {
            return Double.toString(normalized);
        }
        if (normalized == Math.rint(normalized) && Math.abs(normalized) < 1e15) {
            return Long.toString((long) normalized);
        }
        return BigDecimal.valueOf(normalized).stripTrailingZeros().toPlainString();
    }

    public static double normalizeZero(double value) {
        return value == 0.0 ? 0.0 : value;
    }
}
