package com.spreadsheet.model;

/**
 * Read-only listener notified after a spreadsheet edit or file load completes.
 */
@FunctionalInterface
public interface SpreadsheetChangeListener {

    void onSpreadsheetChanged(RecalculationEvent event);
}
