package com.spreadsheet.exception;

/**
 * Thrown when an edit or file load introduces a direct or indirect circular cell reference.
 */
public class CircularDependencyException extends SpreadsheetException {

    public CircularDependencyException(String message) {
        super(message);
    }
}
