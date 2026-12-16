package com.spreadsheet.exception;

/**
 * Thrown when a cell coordinate or range string is syntactically invalid or out of bounds.
 */
public class InvalidCoordinateException extends SpreadsheetException {

    public InvalidCoordinateException(String message) {
        super(message);
    }
}
