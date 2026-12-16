package com.spreadsheet.exception;

/**
 * Thrown when evaluating an expression fails at runtime (e.g., division by zero or non-numeric cell).
 */
public class EvaluationException extends SpreadsheetException {

    public EvaluationException(String message) {
        super(message);
    }

    public EvaluationException(String message, Throwable cause) {
        super(message, cause);
    }
}
