package com.spreadsheet.model;

import java.util.Collections;
import java.util.Optional;
import java.util.Set;

/**
 * Polymorphic representation of a spreadsheet cell's content.
 */
public interface Content {

    /**
     * Returns the original entered representation (e.g., "=A1+1", "42", "TOTAL", or "").
     */
    String getRawContent();

    /**
     * Returns the evaluated numeric value of this content, or throws if conversion is invalid.
     */
    double getNumericValue();

    /**
     * Returns the human-readable evaluated value for display in tables and UIs.
     */
    String getDisplayValue();

    default Set<CellCoordinate> getDependencies() {
        return Collections.emptySet();
    }

    default void attach(Cell owner, Spreadsheet spreadsheet) {
    }

    default void detach() {
    }

    default void invalidate() {
    }

    default void evaluate() {
    }

    default boolean isEmpty() {
        return false;
    }

    default boolean isFormula() {
        return false;
    }

    default boolean isNumeric() {
        return false;
    }

    default boolean isCacheValid() {
        return true;
    }

    default int getEvaluationCount() {
        return 0;
    }

    default Optional<String> getEvaluationError() {
        return Optional.empty();
    }
}
