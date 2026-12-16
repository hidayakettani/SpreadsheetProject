package com.spreadsheet.ui.console;

import com.spreadsheet.model.Spreadsheet;
import com.spreadsheet.storage.S2VSpreadsheetStorage;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Entry point for the standalone console spreadsheet application.
 */
public class ConsoleApplication {

    public static void main(String[] args) {
        Spreadsheet spreadsheet = new Spreadsheet();
        S2VSpreadsheetStorage storage = new S2VSpreadsheetStorage();
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        ConsoleUI ui = new ConsoleUI(spreadsheet, storage, reader, System.out);
        ui.run();
    }
}
