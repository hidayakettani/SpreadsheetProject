package com.spreadsheet.model;

import com.spreadsheet.exception.InvalidNumericValueException;

import java.util.Objects;
import java.util.OptionalDouble;

/**
 * Textual cell content, including empty text.
 * Empty text evaluates numerically to 0; numeric text parses to its number;
 * non-numeric text raises {@link InvalidNumericValueException} when evaluated as a number.
 */
public class TextContent implements Content {

    public static final TextContent EMPTY = new TextContent("");

    private final String text;

    public TextContent(String text) {
        this.text = text == null ? "" : text;
    }

    @Override
    public String getRawContent() {
        return text;
    }

    @Override
    public double getNumericValue() {
        if (text.isEmpty()) {
            return 0.0;
        }
        OptionalDouble parsed = NumberFormatter.tryParse(text);
        if (parsed.isPresent()) {
            return parsed.getAsDouble();
        }
        throw new InvalidNumericValueException(
                "Cannot convert non-numeric text '" + text + "' to a number");
    }

    @Override
    public String getDisplayValue() {
        return text;
    }

    @Override
    public boolean isEmpty() {
        return text.isEmpty();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TextContent that)) {
            return false;
        }
        return text.equals(that.text);
    }

    @Override
    public int hashCode() {
        return Objects.hash(text);
    }
}
