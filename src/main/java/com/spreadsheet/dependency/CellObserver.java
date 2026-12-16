package com.spreadsheet.dependency;

import com.spreadsheet.model.CellCoordinate;

import java.util.Optional;

/**
 * Observer contract for formula cells that depend on referenced {@link CellSubject} cells.
 */
public interface CellObserver {

    /**
     * Called when an observed cell's content or evaluated value changes.
     */
    void onDependencyInvalidated(CellSubject subject, InvalidationCollector collector);

    /**
     * Optional read-only coordinate of this observer for dependency inspection.
     */
    default Optional<CellCoordinate> getObserverCoordinate() {
        return Optional.empty();
    }
}
