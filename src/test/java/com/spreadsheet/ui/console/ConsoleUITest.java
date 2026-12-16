package com.spreadsheet.ui.console;

import com.spreadsheet.model.Spreadsheet;
import com.spreadsheet.storage.S2VSpreadsheetStorage;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ConsoleUITest {

    @Test
    void handlesMenuWorkflowAndErrorMessagesGracefully() {
        String scriptedInput = String.join("\n",
                "3", "A1", "10",
                "3", "B1", "=A1*2",
                "3", "B1", "=B1+1",   // circular dependency error should be displayed, not crash
                "4", "B1",
                "5", "B1",
                "6",
                "7"
        ) + "\n";

        Spreadsheet spreadsheet = new Spreadsheet();
        S2VSpreadsheetStorage storage = new S2VSpreadsheetStorage();
        BufferedReader reader = new BufferedReader(new StringReader(scriptedInput));
        ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(outBytes, true, StandardCharsets.UTF_8);

        ConsoleUI ui = new ConsoleUI(spreadsheet, storage, reader, out);
        ui.run();

        String output = outBytes.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("Circular dependency detected"));
        assertTrue(output.contains("B1 original content: =A1*2"));
        assertTrue(output.contains("B1 evaluated value: 20"));
        assertTrue(output.contains("|   A    |   B    |"));
        assertTrue(output.contains("Goodbye."));
    }
}
