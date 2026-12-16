package com.spreadsheet.exception;

/**
 * Thrown when a formula cannot be tokenized or parsed into a valid expression tree.
 */
public class FormulaSyntaxException extends SpreadsheetException {

    public FormulaSyntaxException(String message) {
        super(message);
    }
}
