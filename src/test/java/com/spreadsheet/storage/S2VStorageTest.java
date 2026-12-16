package com.spreadsheet.storage;

import com.spreadsheet.exception.CircularDependencyException;
import com.spreadsheet.exception.FormulaSyntaxException;
import com.spreadsheet.exception.StorageException;
import com.spreadsheet.model.Spreadsheet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class S2VStorageTest {

    @TempDir
    Path tempDir;

    @Test
    void savesAndLoadsPromptExamplePreservingOriginalContentsAndEmptyCells() throws IOException {
        Spreadsheet original = new Spreadsheet();
        original.setCellContent("A1", "=C1+C2");
        original.setCellContent("B1", "4");
        original.setCellContent("C1", "1");
        original.setCellContent("C2", "2");
        original.setCellContent("B3", "TOTAL");
        original.setCellContent("C3", "=A1+B1");

        Path file = tempDir.resolve("example.s2v");
        S2VSpreadsheetStorage storage = new S2VSpreadsheetStorage();
        storage.save(original, file);

        String rawFile = Files.readString(file, StandardCharsets.UTF_8).replace("\r\n", "\n");
        assertEquals("=C1+C2;4;1\n;;2\n;TOTAL;=A1+B1", rawFile);

        Spreadsheet loaded = storage.load(file);
        assertEquals("=C1+C2", loaded.getOriginalContent("A1"));
        assertEquals(3.0, loaded.getNumericValue("A1"));
        assertEquals(4.0, loaded.getNumericValue("B1"));
        assertEquals(1.0, loaded.getNumericValue("C1"));
        assertEquals(2.0, loaded.getNumericValue("C2"));
        assertEquals("", loaded.getOriginalContent("A2"));
        assertEquals("", loaded.getDisplayValue("A3"));
        assertEquals("TOTAL", loaded.getDisplayValue("B3"));
        assertEquals("=A1+B1", loaded.getOriginalContent("C3"));
        assertEquals(7.0, loaded.getNumericValue("C3"));
    }

    @Test
    void convertsFormulaSemicolonsToCommasOnSaveAndBackOnLoad() throws IOException {
        Spreadsheet sheet = new Spreadsheet();
        sheet.setCellContent("A1", "10");
        sheet.setCellContent("A2", "20");
        sheet.setCellContent("B1", "=SUMA(A1:A2;PROMEDIO(A1;A2);5)");

        Path file = tempDir.resolve("functions.s2v");
        S2VSpreadsheetStorage storage = new S2VSpreadsheetStorage();
        storage.save(sheet, file);

        String savedText = Files.readString(file, StandardCharsets.UTF_8);
        assertTrue(savedText.contains("=SUMA(A1:A2,PROMEDIO(A1,A2),5)"));

        Spreadsheet loaded = storage.load(file);
        assertEquals("=SUMA(A1:A2;PROMEDIO(A1;A2);5)", loaded.getOriginalContent("B1"));
        assertEquals(50.0, loaded.getNumericValue("B1"));
    }

    @Test
    void roundTripsComplexNestedFormulaInS2V() throws IOException {
        Spreadsheet sheet = new Spreadsheet();
        sheet.setCellContent("A1", "2");
        sheet.setCellContent("C1", "5");
        int val = 1;
        for (int r = 2; r <= 5; r++) {
            sheet.setCellContent("A" + r, Integer.toString(val++));
            sheet.setCellContent("B" + r, Integer.toString(val++));
        }
        sheet.setCellContent("B6", "2");
        sheet.setCellContent("B7", "4");
        sheet.setCellContent("B8", "6");
        sheet.setCellContent("C6", "4");
        sheet.setCellContent("C7", "4");
        sheet.setCellContent("C8", "4");
        sheet.setCellContent("D6", "8");
        sheet.setCellContent("D7", "2");
        sheet.setCellContent("D8", "2");
        String complex = "=1+A1*((SUMA(A2:B5;PROMEDIO(B6:D8);C1;27)/4)+(D6-D8))";
        sheet.setCellContent("E1", complex);

        Path file = tempDir.resolve("complex.s2v");
        S2VSpreadsheetStorage storage = new S2VSpreadsheetStorage();
        storage.save(sheet, file);

        String savedText = Files.readString(file, StandardCharsets.UTF_8);
        assertTrue(savedText.contains("=1+A1*((SUMA(A2:B5,PROMEDIO(B6:D8),C1,27)/4)+(D6-D8))"));

        Spreadsheet loaded = storage.load(file);
        assertEquals(complex, loaded.getOriginalContent("E1"));
        assertEquals(49.0, loaded.getNumericValue("E1"), 1e-9);
    }

    @Test
    void rejectsCyclicOrMalformedLoadedSpreadsheetsAndPreservesExistingState() throws IOException {
        S2VSpreadsheetStorage storage = new S2VSpreadsheetStorage();

        Path cyclicFile = tempDir.resolve("cycle.s2v");
        Files.writeString(cyclicFile, "=B1+1;=A1+1", StandardCharsets.UTF_8);

        Spreadsheet existing = new Spreadsheet();
        existing.setCellContent("A1", "99");

        assertThrows(CircularDependencyException.class, () -> storage.loadInto(existing, cyclicFile));
        assertEquals(99.0, existing.getNumericValue("A1"));

        Path invalidFormulaFile = tempDir.resolve("bad.s2v");
        Files.writeString(invalidFormulaFile, "=1+", StandardCharsets.UTF_8);
        assertThrows(FormulaSyntaxException.class, () -> storage.load(invalidFormulaFile));

        assertThrows(StorageException.class, () -> storage.load(tempDir.resolve("missing.s2v")));
    }
}
