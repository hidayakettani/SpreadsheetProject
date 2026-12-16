package com.spreadsheet.ui.swing;

import com.spreadsheet.model.Spreadsheet;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SpreadsheetTableModelTest {

    @Test
    void exposesEvaluatedValuesAndReportsErrorsWithoutCorruptingState() {
        Spreadsheet sheet = new Spreadsheet();
        List<String> statuses = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        SpreadsheetTableModel model = new SpreadsheetTableModel(sheet, statuses::add, errors::add);

        model.setValueAt("10", 0, 0); // A1
        model.setValueAt("=A1*3", 0, 1); // B1
        assertEquals("10", model.getValueAt(0, 0));
        assertEquals("30", model.getValueAt(0, 1));
        assertEquals("=A1*3", model.getOriginalContentAt(0, 1));

        // Attempt circular reference in A1
        model.setValueAt("=B1+1", 0, 0);
        assertEquals(1, errors.size());
        assertTrue(errors.get(0).contains("Circular dependency"));
        assertEquals("10", model.getValueAt(0, 0));
        assertEquals("30", model.getValueAt(0, 1));
    }
}
