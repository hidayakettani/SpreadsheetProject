package com.spreadsheet.exception;

/**
 * Base exception for all domain-specific spreadsheet errors.
 */
public class SpreadsheetException extends RuntimeException {

    public SpreadsheetException(String message) {
        super(message);
    }

    public SpreadsheetException(String message, Throwable cause) {
        super(message, cause);
    }
}
