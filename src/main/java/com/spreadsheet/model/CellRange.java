package com.spreadsheet.model;

import com.spreadsheet.exception.InvalidCoordinateException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable rectangular range of cell coordinates defined by two corner coordinates.
 */
public final class CellRange {

    private final CellCoordinate start;
    private final CellCoordinate end;

    public CellRange(CellCoordinate cornerA, CellCoordinate cornerB) {
        if (cornerA == null || cornerB == null) {
            throw new InvalidCoordinateException("Range corners cannot be null");
        }
        int minRow = Math.min(cornerA.getRow(), cornerB.getRow());
        int minCol = Math.min(cornerA.getColumn(), cornerB.getColumn());
        int maxRow = Math.max(cornerA.getRow(), cornerB.getRow());
        int maxCol = Math.max(cornerA.getColumn(), cornerB.getColumn());
        this.start = new CellCoordinate(minRow, minCol);
        this.end = new CellCoordinate(maxRow, maxCol);
    }

    /**
     * Parses a range expression of the form "A1:B5".
     */
    public static CellRange parse(String rangeText) {
        if (rangeText == null) {
            throw new InvalidCoordinateException("Cell range cannot be null");
        }
        String trimmed = rangeText.trim();
        int colonIdx = trimmed.indexOf(':');
        if (colonIdx <= 0 || colonIdx != trimmed.lastIndexOf(':') || colonIdx == trimmed.length() - 1) {
            throw new InvalidCoordinateException("Invalid cell range: '" + rangeText + "'");
        }
        CellCoordinate first = CellCoordinate.parse(trimmed.substring(0, colonIdx));
        CellCoordinate second = CellCoordinate.parse(trimmed.substring(colonIdx + 1));
        return new CellRange(first, second);
    }

    public CellCoordinate getStart() {
        return start;
    }

    public CellCoordinate getEnd() {
        return end;
    }

    public boolean contains(CellCoordinate coordinate) {
        if (coordinate == null) {
            return false;
        }
        return coordinate.getRow() >= start.getRow()
                && coordinate.getRow() <= end.getRow()
                && coordinate.getColumn() >= start.getColumn()
                && coordinate.getColumn() <= end.getColumn();
    }

    /**
     * Returns all coordinates enclosed by this rectangular range in row-major order.
     */
    public List<CellCoordinate> getCoordinates() {
        List<CellCoordinate> coordinates = new ArrayList<>();
        for (int row = start.getRow(); row <= end.getRow(); row++) {
            for (int col = start.getColumn(); col <= end.getColumn(); col++) {
                coordinates.add(new CellCoordinate(row, col));
            }
        }
        return Collections.unmodifiableList(coordinates);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CellRange cellRange)) {
            return false;
        }
        return start.equals(cellRange.start) && end.equals(cellRange.end);
    }

    @Override
    public int hashCode() {
        return Objects.hash(start, end);
    }

    @Override
    public String toString() {
        return start + ":" + end;
    }
}
