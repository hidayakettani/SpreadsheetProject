package com.spreadsheet.ui.console;

import com.spreadsheet.exception.SpreadsheetException;
import com.spreadsheet.model.CellCoordinate;
import com.spreadsheet.model.Spreadsheet;
import com.spreadsheet.storage.SpreadsheetStorage;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

/**
 * Console user interface decoupled from spreadsheet domain logic.
 */
public class ConsoleUI {

    private final Spreadsheet spreadsheet;
    private final SpreadsheetStorage storage;
    private final SpreadsheetTableFormatter tableFormatter;
    private final BufferedReader input;
    private final PrintStream output;

    public ConsoleUI(
            Spreadsheet spreadsheet,
            SpreadsheetStorage storage,
            BufferedReader input,
            PrintStream output) {
        this.spreadsheet = Objects.requireNonNull(spreadsheet, "Spreadsheet cannot be null");
        this.storage = Objects.requireNonNull(storage, "Storage cannot be null");
        this.tableFormatter = new SpreadsheetTableFormatter();
        this.input = Objects.requireNonNull(input, "Input reader cannot be null");
        this.output = Objects.requireNonNull(output, "Output stream cannot be null");
    }

    public void run() {
        output.println("=== Java 21 Spreadsheet Application (Console UI) ===");
        boolean running = true;
        while (running) {
            printMenu();
            String choice = readLine("Select an option (1-7): ");
            if (choice == null) {
                break;
            }
            switch (choice.trim()) {
                case "1" -> handleLoad();
                case "2" -> handleSave();
                case "3" -> handleSetCell();
                case "4" -> handleGetOriginalContent();
                case "5" -> handleGetEvaluatedValue();
                case "6" -> handleDisplayTable();
                case "7" -> {
                    output.println("Goodbye.");
                    running = false;
                }
                default -> output.println("Invalid option. Please enter a number from 1 to 7.");
            }
        }
    }

    private void printMenu() {
        output.println();
        output.println("Menu:");
        output.println("  1. Load spreadsheet (S2V)");
        output.println("  2. Save spreadsheet (S2V)");
        output.println("  3. Set or edit cell content");
        output.println("  4. Get original cell content");
        output.println("  5. Get evaluated cell value");
        output.println("  6. Display spreadsheet table");
        output.println("  7. Exit");
    }

    private void handleLoad() {
        String pathText = readLine("Enter S2V file path to load: ");
        if (pathText == null || pathText.isBlank()) {
            output.println("Error: File path cannot be empty.");
            return;
        }
        try {
            storage.loadInto(spreadsheet, Path.of(pathText.trim()));
            output.println("Spreadsheet loaded successfully from '" + pathText.trim() + "'.");
        } catch (SpreadsheetException | IllegalArgumentException e) {
            output.println("Load error: " + e.getMessage());
        }
    }

    private void handleSave() {
        String pathText = readLine("Enter S2V file path to save: ");
        if (pathText == null || pathText.isBlank()) {
            output.println("Error: File path cannot be empty.");
            return;
        }
        try {
            storage.save(spreadsheet, Path.of(pathText.trim()));
            output.println("Spreadsheet saved successfully to '" + pathText.trim() + "'.");
        } catch (SpreadsheetException | IllegalArgumentException e) {
            output.println("Save error: " + e.getMessage());
        }
    }

    private void handleSetCell() {
        String coordText = readLine("Enter cell coordinate (e.g., A1): ");
        if (coordText == null) {
            return;
        }
        try {
            CellCoordinate coord = CellCoordinate.parse(coordText);
            String contentText = readLine("Enter content (number, text, =formula, or empty to clear): ");
            if (contentText == null) {
                return;
            }
            spreadsheet.setCellContent(coord, contentText);
            Optional<String> evalError = spreadsheet.getEvaluationError(coord);
            if (evalError.isPresent()) {
                output.println("Cell " + coord + " saved, evaluation warning: " + evalError.get());
            } else {
                String display = spreadsheet.getDisplayValue(coord);
                output.println("Cell " + coord + " updated. Evaluated value: "
                        + (display.isEmpty() ? "(empty)" : display));
            }
        } catch (SpreadsheetException e) {
            output.println("Error: " + e.getMessage());
        }
    }

    private void handleGetOriginalContent() {
        String coordText = readLine("Enter cell coordinate (e.g., A1): ");
        if (coordText == null) {
            return;
        }
        try {
            CellCoordinate coord = CellCoordinate.parse(coordText);
            String raw = spreadsheet.getOriginalContent(coord);
            output.println(coord + " original content: " + (raw.isEmpty() ? "(empty)" : raw));
        } catch (SpreadsheetException e) {
            output.println("Error: " + e.getMessage());
        }
    }

    private void handleGetEvaluatedValue() {
        String coordText = readLine("Enter cell coordinate (e.g., A1): ");
        if (coordText == null) {
            return;
        }
        try {
            CellCoordinate coord = CellCoordinate.parse(coordText);
            Optional<String> evalError = spreadsheet.getEvaluationError(coord);
            if (evalError.isPresent()) {
                output.println(coord + " evaluation error: " + evalError.get());
                return;
            }
            String display = spreadsheet.getDisplayValue(coord);
            if (display.isEmpty()) {
                output.println(coord + " evaluated value: (empty) [numeric: 0]");
                return;
            }
            try {
                double numeric = spreadsheet.getNumericValue(coord);
                output.println(coord + " evaluated value: " + display + " [numeric: " + numeric + "]");
            } catch (SpreadsheetException nonNumeric) {
                output.println(coord + " evaluated value: " + display + " [text]");
            }
        } catch (SpreadsheetException e) {
            output.println("Error: " + e.getMessage());
        }
    }

    private void handleDisplayTable() {
        output.println();
        output.print(tableFormatter.format(spreadsheet));
    }

    private String readLine(String prompt) {
        output.print(prompt);
        output.flush();
        try {
            return input.readLine();
        } catch (IOException e) {
            output.println("Input error: " + e.getMessage());
            return null;
        }
    }
}
