package com.spreadsheet.ui.swing;

import com.spreadsheet.model.CellCoordinate;
import com.spreadsheet.model.FormulaContent;
import com.spreadsheet.model.Spreadsheet;
import org.junit.jupiter.api.Test;

import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SpreadsheetClipboardServiceTest {

    @Test
    void copiesAndPastesRectangularBlocksPreservingOriginalFormulasWithinCellFlow() throws Exception {
        Spreadsheet sheet = new Spreadsheet();
        sheet.setCellContent("A1", "10");
        sheet.setCellContent("B1", "20");
        sheet.setCellContent("A2", "=A1+B1");
        sheet.setCellContent("B2", "=SUMA(A1:B1;5)");

        Clipboard localClipboard = new Clipboard("test");
        SpreadsheetClipboardService service = new SpreadsheetClipboardService(sheet);

        service.copySelection(CellCoordinate.parse("A1"), 2, 2, localClipboard);

        // External TSV flavor exposes evaluated display values for Excel/Google Sheets
        String tsv = (String) localClipboard.getData(DataFlavor.stringFlavor);
        assertEquals("10\t20\n30\t35", tsv);

        // Pasting within CellFlow preserves original formulas and wires Observer dependencies
        SpreadsheetClipboardService.PasteResult result =
                service.pasteFromClipboard(CellCoordinate.parse("D1"), 1, 1, localClipboard);
        assertFalse(result.hasError());
        assertEquals(4, result.pastedCells());

        assertEquals("10", sheet.getOriginalContent("D1"));
        assertEquals("20", sheet.getOriginalContent("E1"));
        assertEquals("=A1+B1", sheet.getOriginalContent("D2"));
        assertEquals("=SUMA(A1:B1;5)", sheet.getOriginalContent("E2"));
        assertEquals(30.0, sheet.getNumericValue("D2"));
        assertEquals(35.0, sheet.getNumericValue("E2"));

        // Dependencies work on pasted formulas
        sheet.setCellContent("A1", "50");
        assertEquals(70.0, sheet.getNumericValue("D2"));
    }

    @Test
    void pastesExternalTsvFromExcelOrGoogleSheetsAndRejectsCyclesSafely() {
        Spreadsheet sheet = new Spreadsheet();
        sheet.setCellContent("A1", "5");
        sheet.setCellContent("B1", "=A1+1");

        Clipboard localClipboard = new Clipboard("test");
        // Simulates rectangular TSV copied from Excel (with Windows CRLF + trailing newline)
        localClipboard.setContents(new StringSelection("100\t200\r\n=C1+D1\t=B2*2\r\n"), null);

        SpreadsheetClipboardService service = new SpreadsheetClipboardService(sheet);
        SpreadsheetClipboardService.PasteResult result =
                service.pasteFromClipboard(CellCoordinate.parse("C1"), 1, 1, localClipboard);

        assertFalse(result.hasError());
        assertEquals(100.0, sheet.getNumericValue("C1"));
        assertEquals(200.0, sheet.getNumericValue("D1"));
        assertEquals(300.0, sheet.getNumericValue("C2"));

        // Pasting a cyclic formula into A1 preserves A1's previous valid value (5)
        localClipboard.setContents(new StringSelection("=B1+1"), null);
        SpreadsheetClipboardService.PasteResult cycleResult =
                service.pasteFromClipboard(CellCoordinate.parse("A1"), 1, 1, localClipboard);

        assertTrue(cycleResult.hasError());
        assertEquals(CellCoordinate.parse("A1"), cycleResult.failedCoordinate());
        assertEquals(5.0, sheet.getNumericValue("A1"));
        assertEquals(6.0, sheet.getNumericValue("B1"));
    }

    @Test
    void cutSelectionClearsSourceCellsAndInvalidatesDependents() {
        Spreadsheet sheet = new Spreadsheet();
        sheet.setCellContent("A1", "15");
        sheet.setCellContent("B1", "=A1*2");
        assertEquals(30.0, sheet.getNumericValue("B1"));

        Clipboard localClipboard = new Clipboard("test");
        SpreadsheetClipboardService service = new SpreadsheetClipboardService(sheet);

        service.cutSelection(CellCoordinate.parse("A1"), 1, 1, localClipboard);
        assertEquals("", sheet.getOriginalContent("A1"));
        // B1 depends on A1; empty A1 evaluates to 0 -> B1 recalculates to 0
        assertEquals(0.0, sheet.getNumericValue("B1"));
        assertTrue(((FormulaContent) sheet.getCell("B1").getContent()).isCacheValid());

        // Paste cut content into A1 again
        service.pasteFromClipboard(CellCoordinate.parse("A1"), 1, 1, localClipboard);
        assertEquals(15.0, sheet.getNumericValue("A1"));
        assertEquals(30.0, sheet.getNumericValue("B1"));
    }

    @Test
    void parsesTsvWithEmptyCellsAndTrailingNewline() {
        List<List<String>> parsed = SpreadsheetClipboardService.parseTsv("1\t\t3\r\n\tTOTAL\t=A1+C1\r\n");
        assertEquals(2, parsed.size());
        assertEquals(List.of("1", "", "3"), parsed.get(0));
        assertEquals(List.of("", "TOTAL", "=A1+C1"), parsed.get(1));
    }
}
