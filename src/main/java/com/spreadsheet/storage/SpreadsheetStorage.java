package com.spreadsheet.storage;

import com.spreadsheet.model.Spreadsheet;

import java.nio.file.Path;

/**
 * Persistence contract for saving and loading {@link Spreadsheet} instances.
 */
public interface SpreadsheetStorage {

    void save(Spreadsheet spreadsheet, Path filePath);

    Spreadsheet load(Path filePath);

    void loadInto(Spreadsheet target, Path filePath);
}
