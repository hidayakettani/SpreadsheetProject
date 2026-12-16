package com.spreadsheet.model;

import java.util.Objects;

/**
 * Numeric cell content storing a finite double value.
 */
public class NumericContent implements Content {

    private final double value;

    public NumericContent(double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Numeric content must be finite");
        }
        this.value = NumberFormatter.normalizeZero(value);
    }

    @Override
    public String getRawContent() {
        return NumberFormatter.format(value);
    }

    @Override
    public double getNumericValue() {
        return value;
    }

    @Override
    public String getDisplayValue() {
        return NumberFormatter.format(value);
    }

    @Override
    public boolean isNumeric() {
        return true;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof NumericContent that)) {
            return false;
        }
        return Double.compare(that.value, value) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }
}
