package com.spreadsheet.ui.console;

import com.spreadsheet.model.CellCoordinate;
import com.spreadsheet.model.Spreadsheet;

/**
 * Renders evaluated spreadsheet values as an aligned text table with row and column headers.
 */
public class SpreadsheetTableFormatter {

    private static final int DEFAULT_MIN_ROWS = 5;
    private static final int DEFAULT_MIN_COLS = 5;
    private static final int MIN_COL_WIDTH = 6;

    public String format(Spreadsheet spreadsheet) {
        int rows = Math.max(DEFAULT_MIN_ROWS, spreadsheet.getMaxRow());
        int cols = Math.max(DEFAULT_MIN_COLS, spreadsheet.getMaxColumn());

        int rowHeaderWidth = Math.max(2, Integer.toString(rows).length());
        int[] colWidths = new int[cols];

        for (int col = 1; col <= cols; col++) {
            String colLabel = CellCoordinate.columnToLabel(col);
            int width = Math.max(MIN_COL_WIDTH, colLabel.length());
            for (int row = 1; row <= rows; row++) {
                String value = spreadsheet.getDisplayValue(new CellCoordinate(row, col));
                width = Math.max(width, value.length());
            }
            colWidths[col - 1] = width;
        }

        StringBuilder sb = new StringBuilder();
        String separator = buildSeparator(rowHeaderWidth, colWidths);

        sb.append(separator);
        sb.append(buildHeaderRow(rowHeaderWidth, colWidths));
        sb.append(separator);

        for (int row = 1; row <= rows; row++) {
            sb.append(String.format("| %" + rowHeaderWidth + "d |", row));
            for (int col = 1; col <= cols; col++) {
                String value = spreadsheet.getDisplayValue(new CellCoordinate(row, col));
                sb.append(" ").append(padRight(value, colWidths[col - 1])).append(" |");
            }
            sb.append(System.lineSeparator());
        }
        sb.append(separator);
        return sb.toString();
    }

    private String buildHeaderRow(int rowHeaderWidth, int[] colWidths) {
        StringBuilder sb = new StringBuilder();
        sb.append("| ").append(padRight("", rowHeaderWidth)).append(" |");
        for (int col = 1; col <= colWidths.length; col++) {
            String label = CellCoordinate.columnToLabel(col);
            sb.append(" ").append(center(label, colWidths[col - 1])).append(" |");
        }
        sb.append(System.lineSeparator());
        return sb.toString();
    }

    private String buildSeparator(int rowHeaderWidth, int[] colWidths) {
        StringBuilder sb = new StringBuilder();
        sb.append("+").append("-".repeat(rowHeaderWidth + 2)).append("+");
        for (int width : colWidths) {
            sb.append("-".repeat(width + 2)).append("+");
        }
        sb.append(System.lineSeparator());
        return sb.toString();
    }

    private String padRight(String text, int width) {
        if (text.length() >= width) {
            return text;
        }
        return text + " ".repeat(width - text.length());
    }

    private String center(String text, int width) {
        if (text.length() >= width) {
            return text;
        }
        int left = (width - text.length()) / 2;
        int right = width - text.length() - left;
        return " ".repeat(left) + text + " ".repeat(right);
    }
}
