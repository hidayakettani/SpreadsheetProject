package com.spreadsheet.model;

import com.spreadsheet.exception.InvalidCoordinateException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CellCoordinateTest {

    @Test
    void parsesSingleAndMultiLetterColumns() {
        CellCoordinate a1 = CellCoordinate.parse("A1");
        assertEquals(1, a1.getRow());
        assertEquals(1, a1.getColumn());
        assertEquals("A1", a1.toString());

        CellCoordinate z10 = CellCoordinate.parse("z10");
        assertEquals(10, z10.getRow());
        assertEquals(26, z10.getColumn());
        assertEquals("Z10", z10.toString());

        CellCoordinate aa1 = CellCoordinate.parse("AA1");
        assertEquals(27, aa1.getColumn());
        assertEquals("AA1", aa1.toString());

        CellCoordinate ab25 = CellCoordinate.parse("AB25");
        assertEquals(25, ab25.getRow());
        assertEquals(28, ab25.getColumn());
        assertEquals("AB25", ab25.toString());
    }

    @Test
    void convertsColumnIndicesToLabelsAndBack() {
        assertEquals("A", CellCoordinate.columnToLabel(1));
        assertEquals("Z", CellCoordinate.columnToLabel(26));
        assertEquals("AA", CellCoordinate.columnToLabel(27));
        assertEquals("AZ", CellCoordinate.columnToLabel(52));
        assertEquals("BA", CellCoordinate.columnToLabel(53));
        assertEquals("ZZ", CellCoordinate.columnToLabel(702));
        assertEquals("AAA", CellCoordinate.columnToLabel(703));

        for (int col = 1; col <= 800; col++) {
            String label = CellCoordinate.columnToLabel(col);
            assertEquals(col, CellCoordinate.labelToColumn(label));
        }
    }

    @Test
    void rejectsInvalidCoordinates() {
        assertThrows(InvalidCoordinateException.class, () -> CellCoordinate.parse(null));
        assertThrows(InvalidCoordinateException.class, () -> CellCoordinate.parse(""));
        assertThrows(InvalidCoordinateException.class, () -> CellCoordinate.parse("A0"));
        assertThrows(InvalidCoordinateException.class, () -> CellCoordinate.parse("0A"));
        assertThrows(InvalidCoordinateException.class, () -> CellCoordinate.parse("12"));
        assertThrows(InvalidCoordinateException.class, () -> CellCoordinate.parse("A"));
        assertThrows(InvalidCoordinateException.class, () -> CellCoordinate.parse("A-1"));
        assertThrows(InvalidCoordinateException.class, () -> new CellCoordinate(0, 1));
        assertThrows(InvalidCoordinateException.class, () -> new CellCoordinate(1, 0));
    }

    @Test
    void cellRangeNormalizesCornersAndExpandsCoordinates() {
        CellRange range = CellRange.parse("B3:A1");
        assertEquals(CellCoordinate.parse("A1"), range.getStart());
        assertEquals(CellCoordinate.parse("B3"), range.getEnd());

        List<CellCoordinate> coords = range.getCoordinates();
        assertEquals(6, coords.size());
        assertTrue(range.contains(CellCoordinate.parse("A2")));
        assertTrue(range.contains(CellCoordinate.parse("B3")));
        assertFalse(range.contains(CellCoordinate.parse("C1")));

        assertThrows(InvalidCoordinateException.class, () -> CellRange.parse("A1"));
        assertThrows(InvalidCoordinateException.class, () -> CellRange.parse("A1:B0"));
    }
}
