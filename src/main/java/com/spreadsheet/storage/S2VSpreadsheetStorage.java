package com.spreadsheet.storage;

import com.spreadsheet.exception.StorageException;
import com.spreadsheet.model.CellCoordinate;
import com.spreadsheet.model.Spreadsheet;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Loads and saves spreadsheets in S2V (Semicolon Separated Values) format.
 * Stores original cell contents and converts formula argument separators between
 * internal semicolons (';') and file-level commas (',').
 */
public class S2VSpreadsheetStorage implements SpreadsheetStorage {

    private static final String CELL_DELIMITER = ";";

    @Override
    public void save(Spreadsheet spreadsheet, Path filePath) {
        Objects.requireNonNull(spreadsheet, "Spreadsheet cannot be null");
        Objects.requireNonNull(filePath, "File path cannot be null");

        int maxRow = spreadsheet.getMaxRow();
        int maxCol = spreadsheet.getMaxColumn();

        try {
            Path parent = filePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8)) {
                for (int row = 1; row <= maxRow; row++) {
                    String line = serializeRow(spreadsheet, row, maxCol);
                    writer.write(line);
                    if (row < maxRow) {
                        writer.newLine();
                    }
                }
            }
        } catch (IOException e) {
            throw new StorageException("Failed to save spreadsheet to '" + filePath + "': " + e.getMessage(), e);
        }
    }

    @Override
    public Spreadsheet load(Path filePath) {
        Spreadsheet spreadsheet = new Spreadsheet();
        loadInto(spreadsheet, filePath);
        return spreadsheet;
    }

    @Override
    public void loadInto(Spreadsheet target, Path filePath) {
        Objects.requireNonNull(target, "Target spreadsheet cannot be null");
        Objects.requireNonNull(filePath, "File path cannot be null");

        if (!Files.exists(filePath)) {
            throw new StorageException("File not found: '" + filePath + "'");
        }
        if (Files.isDirectory(filePath)) {
            throw new StorageException("Path is a directory, not a file: '" + filePath + "'");
        }

        Map<CellCoordinate, String> rawInputs = new LinkedHashMap<>();
        try (BufferedReader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            String line;
            int row = 1;
            while ((line = reader.readLine()) != null) {
                parseRow(line, row, rawInputs);
                row++;
            }
        } catch (IOException e) {
            throw new StorageException("Failed to read spreadsheet from '" + filePath + "': " + e.getMessage(), e);
        }

        target.replaceAll(rawInputs);
    }

    private String serializeRow(Spreadsheet spreadsheet, int row, int maxCol) {
        int lastNonEmptyCol = 0;
        for (int col = maxCol; col >= 1; col--) {
            String raw = spreadsheet.getOriginalContent(new CellCoordinate(row, col));
            if (!raw.isEmpty()) {
                lastNonEmptyCol = col;
                break;
            }
        }
        if (lastNonEmptyCol == 0) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        for (int col = 1; col <= lastNonEmptyCol; col++) {
            if (col > 1) {
                sb.append(CELL_DELIMITER);
            }
            String raw = spreadsheet.getOriginalContent(new CellCoordinate(row, col));
            sb.append(encodeCellForSave(raw));
        }
        return sb.toString();
    }

    private void parseRow(String line, int row, Map<CellCoordinate, String> rawInputs) {
        if (line.isEmpty()) {
            return;
        }
        String[] tokens = line.split(CELL_DELIMITER, -1);
        for (int i = 0; i < tokens.length; i++) {
            String token = tokens[i];
            if (!token.isEmpty()) {
                int col = i + 1;
                rawInputs.put(new CellCoordinate(row, col), decodeCellOnLoad(token));
            }
        }
    }

    private String encodeCellForSave(String rawContent) {
        if (rawContent.startsWith("=")) {
            return rawContent.replace(';', ',');
        }
        return rawContent;
    }

    private String decodeCellOnLoad(String fileToken) {
        if (fileToken.startsWith("=")) {
            return fileToken.replace(',', ';');
        }
        return fileToken;
    }
}
