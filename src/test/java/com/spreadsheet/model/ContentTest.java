package com.spreadsheet.model;

import com.spreadsheet.exception.InvalidNumericValueException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ContentTest {

    @Test
    void emptyTextHasNumericValueZeroAndEmptyDisplay() {
        TextContent empty = new TextContent("");
        assertTrue(empty.isEmpty());
        assertEquals("", empty.getRawContent());
        assertEquals("", empty.getDisplayValue());
        assertEquals(0.0, empty.getNumericValue());
    }

    @Test
    void numericTextConvertsToNumber() {
        TextContent integerText = new TextContent("42");
        assertEquals("42", integerText.getDisplayValue());
        assertEquals(42.0, integerText.getNumericValue());

        TextContent decimalText = new TextContent("  -3.5 ");
        assertEquals(-3.5, decimalText.getNumericValue());
    }

    @Test
    void nonNumericTextThrowsWhenRequestedAsNumber() {
        TextContent text = new TextContent("TOTAL");
        assertEquals("TOTAL", text.getDisplayValue());
        assertThrows(InvalidNumericValueException.class, text::getNumericValue);

        TextContent suffixText = new TextContent("10d");
        assertThrows(InvalidNumericValueException.class, suffixText::getNumericValue);

        TextContent nanText = new TextContent("NaN");
        assertThrows(InvalidNumericValueException.class, nanText::getNumericValue);
    }

    @Test
    void numericContentFormatsCleanly() {
        NumericContent whole = new NumericContent(4.0);
        assertEquals("4", whole.getRawContent());
        assertEquals("4", whole.getDisplayValue());
        assertEquals(4.0, whole.getNumericValue());

        NumericContent negZero = new NumericContent(-0.0);
        assertEquals("0", negZero.getDisplayValue());
        assertEquals(0.0, negZero.getNumericValue());

        NumericContent decimal = new NumericContent(3.25);
        assertEquals("3.25", decimal.getDisplayValue());
    }
}
