package com.spreadsheet.exception;

/**
 * Thrown when non-numeric text is requested in a numeric context.
 */
public class InvalidNumericValueException extends SpreadsheetException {

    public InvalidNumericValueException(String message) {
        super(message);
    }
}
