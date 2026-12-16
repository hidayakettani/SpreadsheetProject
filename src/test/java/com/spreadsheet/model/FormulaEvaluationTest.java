package com.spreadsheet.model;

import com.spreadsheet.exception.EvaluationException;
import com.spreadsheet.exception.FormulaSyntaxException;
import com.spreadsheet.exception.InvalidNumericValueException;
import com.spreadsheet.formula.FormulaParser;
import com.spreadsheet.formula.FormulaTokenizer;
import com.spreadsheet.formula.RpnToken;
import com.spreadsheet.formula.ShuntingYardConverter;
import com.spreadsheet.formula.Token;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FormulaEvaluationTest {

    @Test
    void evaluatesArithmeticAndPrecedence() {
        Spreadsheet sheet = new Spreadsheet();
        sheet.setCellContent("A1", "=12*4+5");
        sheet.setCellContent("A2", "=12*(4+5)");
        sheet.setCellContent("A3", "=100-20/4+3*2");

        assertEquals("=12*4+5", sheet.getOriginalContent("A1"));
        assertEquals(53.0, sheet.getNumericValue("A1"));
        assertEquals("53", sheet.getDisplayValue("A1"));

        assertEquals(108.0, sheet.getNumericValue("A2"));
        assertEquals(101.0, sheet.getNumericValue("A3"));
    }

    @Test
    void evaluatesUnaryMinusAndCellReferences() {
        Spreadsheet sheet = new Spreadsheet();
        sheet.setCellContent("A1", "10");
        sheet.setCellContent("B2", "4");

        sheet.setCellContent("C1", "=-5");
        sheet.setCellContent("C2", "=-A1");
        sheet.setCellContent("C3", "=-(A1+B2)");
        sheet.setCellContent("C4", "=3*-2");
        sheet.setCellContent("C5", "=--A1");
        sheet.setCellContent("C6", "=A1*(B2+3)");

        assertEquals(-5.0, sheet.getNumericValue("C1"));
        assertEquals(-10.0, sheet.getNumericValue("C2"));
        assertEquals(-14.0, sheet.getNumericValue("C3"));
        assertEquals(-6.0, sheet.getNumericValue("C4"));
        assertEquals(10.0, sheet.getNumericValue("C5"));
        assertEquals(70.0, sheet.getNumericValue("C6"));
    }

    @Test
    void verifiesRpnConversionOrder() {
        FormulaTokenizer tokenizer = new FormulaTokenizer();
        ShuntingYardConverter shuntingYard = new ShuntingYardConverter();

        List<Token> tokens = tokenizer.tokenize("A1*(B2+3)");
        List<RpnToken> rpn = shuntingYard.toRpn(tokens);
        List<String> lexemes = rpn.stream().map(RpnToken::getLexeme).toList();

        assertEquals(List.of("A1", "B2", "3", "+", "*"), lexemes);
    }

    @Test
    void handlesEmptyAndNumericTextReferencesInFormulas() {
        Spreadsheet sheet = new Spreadsheet();
        sheet.setCellContent(CellCoordinate.parse("A1"), new TextContent("15"));
        sheet.setCellContent("B1", "=A1+C1+2"); // C1 is empty -> 0

        assertEquals(17.0, sheet.getNumericValue("B1"));
        assertEquals("", sheet.getDisplayValue("C1"));
    }

    @Test
    void reportsEvaluationErrorsWithoutCrashing() {
        Spreadsheet sheet = new Spreadsheet();
        sheet.setCellContent("A1", "TOTAL");
        sheet.setCellContent("B1", "=A1+1");
        sheet.setCellContent("C1", "=10/0");

        assertEquals("#ERROR", sheet.getDisplayValue("B1"));
        assertThrows(InvalidNumericValueException.class, () -> sheet.getNumericValue("B1"));
        assertTrue(sheet.getEvaluationError(CellCoordinate.parse("B1")).isPresent());

        assertEquals("#ERROR", sheet.getDisplayValue("C1"));
        assertThrows(EvaluationException.class, () -> sheet.getNumericValue("C1"));
    }

    @Test
    void rejectsInvalidFormulaSyntax() {
        FormulaParser parser = new FormulaParser();

        assertThrows(FormulaSyntaxException.class, () -> parser.parse("="));
        assertThrows(FormulaSyntaxException.class, () -> parser.parse("=1+"));
        assertThrows(FormulaSyntaxException.class, () -> parser.parse("=*2"));
        assertThrows(FormulaSyntaxException.class, () -> parser.parse("=1 2"));
        assertThrows(FormulaSyntaxException.class, () -> parser.parse("=()"));
        assertThrows(FormulaSyntaxException.class, () -> parser.parse("=(1+2"));
        assertThrows(FormulaSyntaxException.class, () -> parser.parse("=1+2)"));
        assertThrows(FormulaSyntaxException.class, () -> parser.parse("=UNKNOWN(1)"));
        assertThrows(FormulaSyntaxException.class, () -> parser.parse("=SUMA()"));
        assertThrows(FormulaSyntaxException.class, () -> parser.parse("=SUMA(1;)"));
        assertThrows(FormulaSyntaxException.class, () -> parser.parse("=SUMA(;1)"));
        assertThrows(FormulaSyntaxException.class, () -> parser.parse("=(1;2)"));
        assertThrows(FormulaSyntaxException.class, () -> parser.parse("=A1:B2"));
        assertThrows(FormulaSyntaxException.class, () -> parser.parse("=1+A1:B2"));
        assertThrows(FormulaSyntaxException.class, () -> parser.parse("=A0+1"));
    }
}
