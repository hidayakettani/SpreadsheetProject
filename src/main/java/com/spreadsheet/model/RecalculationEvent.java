package com.spreadsheet.model;

import java.util.List;

/**
 * Immutable snapshot describing a real spreadsheet update, observer invalidation,
 * and topological recalculation pass.
 */
public record RecalculationEvent(
        CellCoordinate editedCell,
        List<CellCoordinate> invalidatedCells,
        List<CellCoordinate> recalculatedCells,
        boolean bulkLoad) {
}
