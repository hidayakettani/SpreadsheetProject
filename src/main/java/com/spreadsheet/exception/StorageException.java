package com.spreadsheet.exception;

/**
 * Thrown when loading or saving a spreadsheet file fails.
 */
public class StorageException extends SpreadsheetException {

    public StorageException(String message) {
        super(message);
    }

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
