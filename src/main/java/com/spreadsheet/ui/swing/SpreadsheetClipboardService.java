package com.spreadsheet.ui.swing;

import com.spreadsheet.exception.SpreadsheetException;
import com.spreadsheet.model.CellCoordinate;
import com.spreadsheet.model.Spreadsheet;

import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.IOException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Handles Ctrl+C, Ctrl+X, and Ctrl+V clipboard operations for rectangular selections,
 * supporting external Excel / Google Sheets TSV interoperability while preserving original
 * formulas for copies made within CellFlow.
 */
public class SpreadsheetClipboardService {

    public static final DataFlavor CELLFLOW_GRID_FLAVOR =
            new DataFlavor(CellGridClipboardData.class, "CellFlow Grid Data");

    public record CellGridClipboardData(List<List<String>> rawContents) implements Serializable {
    }

    public record PasteResult(
            int pastedCells,
            int targetRows,
            int targetCols,
            CellCoordinate failedCoordinate,
            SpreadsheetException error) {

        public static PasteResult empty() {
            return new PasteResult(0, 0, 0, null, null);
        }

        public boolean hasError() {
            return error != null;
        }
    }

    private final Spreadsheet spreadsheet;

    public SpreadsheetClipboardService(Spreadsheet spreadsheet) {
        this.spreadsheet = Objects.requireNonNull(spreadsheet, "Spreadsheet cannot be null");
    }

    public void copySelection(CellCoordinate topLeft, int rowCount, int colCount, Clipboard clipboard) {
        Objects.requireNonNull(topLeft, "Top-left coordinate cannot be null");
        Objects.requireNonNull(clipboard, "Clipboard cannot be null");
        if (rowCount < 1 || colCount < 1) {
            return;
        }

        List<List<String>> rawMatrix = new ArrayList<>(rowCount);
        List<List<String>> displayMatrix = new ArrayList<>(rowCount);

        for (int r = 0; r < rowCount; r++) {
            List<String> rawRow = new ArrayList<>(colCount);
            List<String> displayRow = new ArrayList<>(colCount);
            for (int c = 0; c < colCount; c++) {
                CellCoordinate coord = new CellCoordinate(topLeft.getRow() + r, topLeft.getColumn() + c);
                rawRow.add(spreadsheet.getOriginalContent(coord));
                displayRow.add(spreadsheet.getDisplayValue(coord));
            }
            rawMatrix.add(List.copyOf(rawRow));
            displayMatrix.add(List.copyOf(displayRow));
        }

        String tsv = formatTsv(displayMatrix);
        CellFlowTransferable transferable = new CellFlowTransferable(new CellGridClipboardData(rawMatrix), tsv);
        clipboard.setContents(transferable, null);
    }

    public void cutSelection(CellCoordinate topLeft, int rowCount, int colCount, Clipboard clipboard) {
        copySelection(topLeft, rowCount, colCount, clipboard);
        for (int r = 0; r < rowCount; r++) {
            for (int c = 0; c < colCount; c++) {
                CellCoordinate coord = new CellCoordinate(topLeft.getRow() + r, topLeft.getColumn() + c);
                spreadsheet.clearCell(coord);
            }
        }
    }

    public PasteResult pasteFromClipboard(
            CellCoordinate anchor,
            int selectionRows,
            int selectionCols,
            Clipboard clipboard) {
        Objects.requireNonNull(anchor, "Anchor coordinate cannot be null");
        Objects.requireNonNull(clipboard, "Clipboard cannot be null");

        Transferable contents = clipboard.getContents(null);
        if (contents == null) {
            return PasteResult.empty();
        }

        List<List<String>> matrix = extractMatrix(contents);
        if (matrix.isEmpty()) {
            return PasteResult.empty();
        }

        boolean singleValueIntoRange = matrix.size() == 1
                && matrix.get(0).size() == 1
                && (selectionRows > 1 || selectionCols > 1);

        int rowsToApply = singleValueIntoRange ? selectionRows : matrix.size();
        int colsToApply = singleValueIntoRange
                ? selectionCols
                : matrix.stream().mapToInt(List::size).max().orElse(0);

        int applied = 0;
        CellCoordinate failedCoord = null;
        SpreadsheetException firstError = null;

        for (int r = 0; r < rowsToApply; r++) {
            List<String> sourceRow = singleValueIntoRange ? matrix.get(0) : matrix.get(r);
            int rowColCount = singleValueIntoRange ? colsToApply : sourceRow.size();
            for (int c = 0; c < rowColCount; c++) {
                CellCoordinate target = new CellCoordinate(anchor.getRow() + r, anchor.getColumn() + c);
                String value = singleValueIntoRange ? sourceRow.get(0) : sourceRow.get(c);
                try {
                    spreadsheet.setCellContent(target, value);
                    applied++;
                } catch (SpreadsheetException ex) {
                    if (firstError == null) {
                        failedCoord = target;
                        firstError = ex;
                    }
                }
            }
        }

        return new PasteResult(applied, rowsToApply, colsToApply, failedCoord, firstError);
    }

    public static String formatTsv(List<List<String>> rows) {
        StringBuilder sb = new StringBuilder();
        for (int r = 0; r < rows.size(); r++) {
            if (r > 0) {
                sb.append('\n');
            }
            List<String> row = rows.get(r);
            for (int c = 0; c < row.size(); c++) {
                if (c > 0) {
                    sb.append('\t');
                }
                sb.append(row.get(c) == null ? "" : row.get(c));
            }
        }
        return sb.toString();
    }

    public static List<List<String>> parseTsv(String text) {
        if (text == null || text.isEmpty()) {
            return List.of();
        }
        String normalized = text.replace("\r\n", "\n").replace('\r', '\n');
        if (normalized.endsWith("\n") && normalized.length() > 1) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        String[] lines = normalized.split("\n", -1);
        List<List<String>> matrix = new ArrayList<>(lines.length);
        for (String line : lines) {
            matrix.add(Arrays.asList(line.split("\t", -1)));
        }
        return matrix;
    }

    private List<List<String>> extractMatrix(Transferable contents) {
        try {
            if (contents.isDataFlavorSupported(CELLFLOW_GRID_FLAVOR)) {
                Object data = contents.getTransferData(CELLFLOW_GRID_FLAVOR);
                if (data instanceof CellGridClipboardData gridData) {
                    return gridData.rawContents();
                }
            }
            if (contents.isDataFlavorSupported(DataFlavor.stringFlavor)) {
                Object data = contents.getTransferData(DataFlavor.stringFlavor);
                if (data instanceof String text) {
                    return parseTsv(text);
                }
            }
        } catch (UnsupportedFlavorException | IOException ignored) {
            return List.of();
        }
        return List.of();
    }

    private static final class CellFlowTransferable implements Transferable {

        private final CellGridClipboardData gridData;
        private final String tsvText;

        private CellFlowTransferable(CellGridClipboardData gridData, String tsvText) {
            this.gridData = gridData;
            this.tsvText = tsvText;
        }

        @Override
        public DataFlavor[] getTransferDataFlavors() {
            return new DataFlavor[]{CELLFLOW_GRID_FLAVOR, DataFlavor.stringFlavor};
        }

        @Override
        public boolean isDataFlavorSupported(DataFlavor flavor) {
            return CELLFLOW_GRID_FLAVOR.equals(flavor) || DataFlavor.stringFlavor.equals(flavor);
        }

        @Override
        public Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException {
            if (CELLFLOW_GRID_FLAVOR.equals(flavor)) {
                return gridData;
            }
            if (DataFlavor.stringFlavor.equals(flavor)) {
                return tsvText;
            }
            throw new UnsupportedFlavorException(flavor);
        }
    }
}
