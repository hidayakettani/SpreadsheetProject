package com.spreadsheet.ui.swing;

import com.spreadsheet.model.CellCoordinate;
import com.spreadsheet.model.Spreadsheet;

import javax.swing.table.AbstractTableModel;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Swing {@link javax.swing.table.TableModel} adapter backed by {@link Spreadsheet}.
 */
public class SpreadsheetTableModel extends AbstractTableModel {

    private static final int MIN_ROWS = 20;
    private static final int MIN_COLUMNS = 15;

    public interface EditOutcomeListener {
        void onEditSuccess(CellCoordinate coord);

        void onEditFailure(CellCoordinate coord, String attemptedInput, RuntimeException error);
    }

    private final Spreadsheet spreadsheet;
    private final Consumer<String> statusListener;
    private final Consumer<String> errorListener;
    private EditOutcomeListener outcomeListener;

    public SpreadsheetTableModel(
            Spreadsheet spreadsheet,
            Consumer<String> statusListener,
            Consumer<String> errorListener) {
        this.spreadsheet = Objects.requireNonNull(spreadsheet, "Spreadsheet cannot be null");
        this.statusListener = Objects.requireNonNull(statusListener);
        this.errorListener = Objects.requireNonNull(errorListener);
    }

    public void setEditOutcomeListener(EditOutcomeListener outcomeListener) {
        this.outcomeListener = outcomeListener;
    }

    @Override
    public int getRowCount() {
        return Math.max(MIN_ROWS, spreadsheet.getMaxRow() + 5);
    }

    @Override
    public int getColumnCount() {
        return Math.max(MIN_COLUMNS, spreadsheet.getMaxColumn() + 3);
    }

    @Override
    public String getColumnName(int column) {
        return CellCoordinate.columnToLabel(column + 1);
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return true;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        CellCoordinate coord = toCoordinate(rowIndex, columnIndex);
        return spreadsheet.getDisplayValue(coord);
    }

    @Override
    public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
        CellCoordinate coord = toCoordinate(rowIndex, columnIndex);
        String rawInput = aValue == null ? "" : aValue.toString();
        try {
            spreadsheet.setCellContent(coord, rawInput);
            fireTableDataChanged();
            spreadsheet.getEvaluationError(coord).ifPresentOrElse(
                    err -> statusListener.accept(coord + " saved with evaluation warning: " + err),
                    () -> statusListener.accept("Updated " + coord));
            if (outcomeListener != null) {
                outcomeListener.onEditSuccess(coord);
            }
        } catch (RuntimeException ex) {
            errorListener.accept(ex.getMessage());
            fireTableCellUpdated(rowIndex, columnIndex);
            if (outcomeListener != null) {
                outcomeListener.onEditFailure(coord, rawInput, ex);
            }
        }
    }

    public CellCoordinate toCoordinate(int rowIndex, int columnIndex) {
        return new CellCoordinate(rowIndex + 1, columnIndex + 1);
    }

    public String getOriginalContentAt(int rowIndex, int columnIndex) {
        return spreadsheet.getOriginalContent(toCoordinate(rowIndex, columnIndex));
    }

    public void refreshStructureAndData() {
        fireTableStructureChanged();
    }
}
