package com.spreadsheet.dependency;

import com.spreadsheet.model.Cell;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Tracks the unique set of cells invalidated during a single change propagation pass.
 */
public class InvalidationCollector {

    private final Set<Cell> affectedCells = new LinkedHashSet<>();

    /**
     * Marks a cell as affected if not already recorded during this propagation.
     *
     * @return {@code true} if the cell was newly marked, {@code false} if already visited.
     */
    public boolean markAffected(Cell cell) {
        return affectedCells.add(cell);
    }

    public Set<Cell> getAffectedCells() {
        return Collections.unmodifiableSet(affectedCells);
    }
}
