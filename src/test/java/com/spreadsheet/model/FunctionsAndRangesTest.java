package com.spreadsheet.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FunctionsAndRangesTest {

    @Test
    void evaluatesAllRequiredFunctionsAndRanges() {
        Spreadsheet sheet = new Spreadsheet();
        sheet.setCellContent("A1", "10");
        sheet.setCellContent("A2", "20");
        sheet.setCellContent("B1", "30");
        sheet.setCellContent("B2", "40");
        sheet.setCellContent("C1", "5");
        sheet.setCellContent("C2", "15");
        sheet.setCellContent("C3", "25");

        sheet.setCellContent("D1", "=SUMA(1;2;3)");
        sheet.setCellContent("D2", "=MAX(A1;C2;100)");
        sheet.setCellContent("D3", "=MAX(A1:B2)");
        sheet.setCellContent("D4", "=MIN(A1:B2)");
        sheet.setCellContent("D5", "=PROMEDIO(C1:C3)");
        sheet.setCellContent("D6", "=SUMA(A1:B2;PROMEDIO(C1:C3);27)");

        assertEquals(6.0, sheet.getNumericValue("D1"));
        assertEquals(100.0, sheet.getNumericValue("D2"));
        assertEquals(40.0, sheet.getNumericValue("D3"));
        assertEquals(10.0, sheet.getNumericValue("D4"));
        assertEquals(15.0, sheet.getNumericValue("D5"));
        // 10+20+30+40 + 15 + 27 = 142
        assertEquals(142.0, sheet.getNumericValue("D6"));
    }

    @Test
    void evaluatesRequiredComplexNestedFormula() {
        Spreadsheet sheet = new Spreadsheet();
        sheet.setCellContent("A1", "2");
        sheet.setCellContent("C1", "5");

        // A2:B5 (4 rows x 2 cols = 8 cells): values 1..8 -> sum = 36
        int val = 1;
        for (int r = 2; r <= 5; r++) {
            sheet.setCellContent("A" + r, Integer.toString(val++));
            sheet.setCellContent("B" + r, Integer.toString(val++));
        }

        // B6:D8 (3 rows x 3 cols = 9 cells): all set to 4 except D6=10 and D8=2
        // Wait: set B6..C8 = 4 (6 cells = 24), D6=10, D7=4, D8=2 -> sum = 40 -> average = 40/9?
        // Let's choose clean integers so average is exact: sum=36 -> 9 cells:
        // B6=2, B7=4, B8=6 (sum 12), C6=4, C7=4, C8=4 (sum 12), D6=8, D7=2, D8=2 (sum 12) -> total=36, avg=4
        sheet.setCellContent("B6", "2");
        sheet.setCellContent("B7", "4");
        sheet.setCellContent("B8", "6");
        sheet.setCellContent("C6", "4");
        sheet.setCellContent("C7", "4");
        sheet.setCellContent("C8", "4");
        sheet.setCellContent("D6", "8");
        sheet.setCellContent("D7", "2");
        sheet.setCellContent("D8", "2");

        // Complex formula:
        // =1+A1*((SUMA(A2:B5;PROMEDIO(B6:D8);C1;27)/4)+(D6-D8))
        // SUMA(A2:B5; PROMEDIO(B6:D8); C1; 27) = 36 + 4 + 5 + 27 = 72
        // 72 / 4 = 18
        // D6 - D8 = 8 - 2 = 6
        // 1 + 2 * (18 + 6) = 1 + 48 = 49
        sheet.setCellContent("E1", "=1+A1*((SUMA(A2:B5;PROMEDIO(B6:D8);C1;27)/4)+(D6-D8))");

        assertEquals(49.0, sheet.getNumericValue("E1"), 1e-9);
    }
}
