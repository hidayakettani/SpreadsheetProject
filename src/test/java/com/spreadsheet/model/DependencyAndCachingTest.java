package com.spreadsheet.model;

import com.spreadsheet.exception.CircularDependencyException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DependencyAndCachingTest {

    @Test
    void detectsDirectAndIndirectCircularDependenciesAndPreservesState() {
        Spreadsheet sheet = new Spreadsheet();
        sheet.setCellContent("A1", "10");
        sheet.setCellContent("B1", "=A1+1");
        sheet.setCellContent("C1", "=B1+1");

        // Direct cycle
        assertThrows(CircularDependencyException.class, () -> sheet.setCellContent("A1", "=A1+1"));
        assertEquals("10", sheet.getOriginalContent("A1"));
        assertEquals(10.0, sheet.getNumericValue("A1"));

        // Indirect cycle: A1 -> C1 -> B1 -> A1
        assertThrows(CircularDependencyException.class, () -> sheet.setCellContent("A1", "=C1+1"));
        assertEquals("10", sheet.getOriginalContent("A1"));
        assertEquals(10.0, sheet.getNumericValue("A1"));
        assertEquals(11.0, sheet.getNumericValue("B1"));
        assertEquals(12.0, sheet.getNumericValue("C1"));
    }

    @Test
    void recalculatesInTopologicalOrderAndCachesResults() {
        Spreadsheet sheet = new Spreadsheet();
        sheet.setCellContent("A1", "2");
        sheet.setCellContent("B1", "=A1+1");
        sheet.setCellContent("C1", "=A1*10");
        sheet.setCellContent("D1", "=B1+C1");
        sheet.setCellContent("Z9", "=50+50"); // Unrelated formula

        FormulaContent d1Formula = (FormulaContent) sheet.getCell("D1").getContent();
        FormulaContent z9Formula = (FormulaContent) sheet.getCell("Z9").getContent();

        assertEquals(23.0, sheet.getNumericValue("D1"));
        assertTrue(d1Formula.isCacheValid());
        int d1CountBefore = d1Formula.getEvaluationCount();
        int z9CountBefore = z9Formula.getEvaluationCount();

        // Repeated reads use the cache without recomputing
        assertEquals(23.0, sheet.getNumericValue("D1"));
        assertEquals(d1CountBefore, d1Formula.getEvaluationCount());

        // Changing A1 invalidates and recalculates B1, C1, D1 once in topological order,
        // without touching unrelated Z9.
        sheet.setCellContent("A1", "5");

        assertEquals(6.0, sheet.getNumericValue("B1"));
        assertEquals(50.0, sheet.getNumericValue("C1"));
        assertEquals(56.0, sheet.getNumericValue("D1"));
        assertEquals(d1CountBefore + 1, d1Formula.getEvaluationCount());
        assertEquals(z9CountBefore, z9Formula.getEvaluationCount());
        assertTrue(z9Formula.isCacheValid());
    }

    @Test
    void unsubscribesFromOldDependenciesWhenFormulaChanges() {
        Spreadsheet sheet = new Spreadsheet();
        sheet.setCellContent("A1", "10");
        sheet.setCellContent("B1", "20");
        sheet.setCellContent("C1", "=A1+5");

        Cell a1 = sheet.getCell("A1");
        Cell b1 = sheet.getCell("B1");
        assertEquals(1, a1.getObserverCount());
        assertEquals(0, b1.getObserverCount());
        assertEquals(15.0, sheet.getNumericValue("C1"));

        // Change C1 to depend on B1 instead of A1
        sheet.setCellContent("C1", "=B1+5");
        assertEquals(0, a1.getObserverCount());
        assertEquals(1, b1.getObserverCount());
        assertEquals(25.0, sheet.getNumericValue("C1"));

        FormulaContent c1Formula = (FormulaContent) sheet.getCell("C1").getContent();
        int countBeforeA1Edit = c1Formula.getEvaluationCount();

        // Editing A1 must NOT trigger recalculation of C1
        sheet.setCellContent("A1", "999");
        assertEquals(countBeforeA1Edit, c1Formula.getEvaluationCount());
        assertEquals(25.0, sheet.getNumericValue("C1"));
    }

    @Test
    void rangeFormulaRecalculatesWhenEmptyCellInsideRangeIsEdited() {
        Spreadsheet sheet = new Spreadsheet();
        sheet.setCellContent("A1", "10");
        sheet.setCellContent("A3", "30");
        sheet.setCellContent("B1", "=SUMA(A1:A3)");

        assertEquals(40.0, sheet.getNumericValue("B1"));

        // Populate previously empty A2
        sheet.setCellContent("A2", "20");
        assertEquals(60.0, sheet.getNumericValue("B1"));
    }

    @Test
    void emitsRealRecalculationEventsAndExposesDependents() {
        Spreadsheet sheet = new Spreadsheet();
        List<RecalculationEvent> events = new ArrayList<>();
        sheet.addChangeListener(events::add);

        sheet.setCellContent("A1", "3");
        sheet.setCellContent("B1", "=A1*2");
        sheet.setCellContent("C1", "=B1+4");

        assertEquals(Set.of(CellCoordinate.parse("B1")), sheet.getDependents(CellCoordinate.parse("A1")));
        assertEquals(Set.of(CellCoordinate.parse("C1")), sheet.getDependents(CellCoordinate.parse("B1")));

        events.clear();
        sheet.setCellContent("A1", "5");

        assertEquals(1, events.size());
        RecalculationEvent evt = events.get(0);
        assertEquals(CellCoordinate.parse("A1"), evt.editedCell());
        assertEquals(List.of(CellCoordinate.parse("B1"), CellCoordinate.parse("C1")), evt.recalculatedCells());
        assertFalse(evt.bulkLoad());
    }
}
