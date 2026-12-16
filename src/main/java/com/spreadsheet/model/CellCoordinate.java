package com.spreadsheet.model;

import com.spreadsheet.exception.InvalidCoordinateException;

import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Immutable value object representing a 1-based spreadsheet cell coordinate (e.g., A1, Z10, AA25).
 */
public final class CellCoordinate implements Comparable<CellCoordinate> {

    private static final Pattern COORDINATE_PATTERN = Pattern.compile("^([A-Za-z]+)([1-9][0-9]*)$");

    private final int row;
    private final int column;

    public CellCoordinate(int row, int column) {
        if (row < 1) {
            throw new InvalidCoordinateException("Row must be >= 1, got: " + row);
        }
        if (column < 1) {
            throw new InvalidCoordinateException("Column must be >= 1, got: " + column);
        }
        this.row = row;
        this.column = column;
    }

    /**
     * Parses a coordinate string such as "A1" or "AB12" (case-insensitive, surrounding whitespace trimmed).
     */
    public static CellCoordinate parse(String reference) {
        if (reference == null) {
            throw new InvalidCoordinateException("Cell coordinate cannot be null");
        }
        String trimmed = reference.trim();
        Matcher matcher = COORDINATE_PATTERN.matcher(trimmed);
        if (!matcher.matches()) {
            throw new InvalidCoordinateException("Invalid cell coordinate: '" + reference + "'");
        }
        String colLabel = matcher.group(1);
        String rowDigits = matcher.group(2);
        int column = labelToColumn(colLabel);
        int row;
        try {
            row = Integer.parseInt(rowDigits);
        } catch (NumberFormatException e) {
            throw new InvalidCoordinateException("Row index out of range in coordinate: '" + reference + "'");
        }
        return new CellCoordinate(row, column);
    }

    /**
     * Converts a 1-based column index into its alphabetic label (1 -> A, 26 -> Z, 27 -> AA).
     */
    public static String columnToLabel(int column) {
        if (column < 1) {
            throw new InvalidCoordinateException("Column must be >= 1, got: " + column);
        }
        StringBuilder sb = new StringBuilder();
        int current = column;
        while (current > 0) {
            int remainder = (current - 1) % 26;
            sb.append((char) ('A' + remainder));
            current = (current - 1) / 26;
        }
        return sb.reverse().toString();
    }

    /**
     * Converts an alphabetic column label into its 1-based column index (A -> 1, Z -> 26, AA -> 27).
     */
    public static int labelToColumn(String label) {
        if (label == null || label.isEmpty()) {
            throw new InvalidCoordinateException("Column label cannot be empty");
        }
        long result = 0;
        String upper = label.toUpperCase();
        for (int i = 0; i < upper.length(); i++) {
            char ch = upper.charAt(i);
            if (ch < 'A' || ch > 'Z') {
                throw new InvalidCoordinateException("Invalid column label: '" + label + "'");
            }
            result = result * 26 + (ch - 'A' + 1);
            if (result > Integer.MAX_VALUE) {
                throw new InvalidCoordinateException("Column label out of range: '" + label + "'");
            }
        }
        return (int) result;
    }

    public int getRow() {
        return row;
    }

    public int getColumn() {
        return column;
    }

    public String getColumnLabel() {
        return columnToLabel(column);
    }

    @Override
    public int compareTo(CellCoordinate other) {
        int rowCmp = Integer.compare(this.row, other.row);
        if (rowCmp != 0) {
            return rowCmp;
        }
        return Integer.compare(this.column, other.column);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CellCoordinate that)) {
            return false;
        }
        return row == that.row && column == that.column;
    }

    @Override
    public int hashCode() {
        return Objects.hash(row, column);
    }

    @Override
    public String toString() {
        return columnToLabel(column) + row;
    }
}
