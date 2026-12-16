package com.spreadsheet.ui.swing;

import com.spreadsheet.model.Spreadsheet;
import com.spreadsheet.storage.S2VSpreadsheetStorage;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Entry point for the optional Java Swing spreadsheet graphical interface (CellFlow).
 */
public class SwingApplication {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Fall back to default Swing look and feel if unavailable.
            }
            Spreadsheet spreadsheet = new Spreadsheet();
            S2VSpreadsheetStorage storage = new S2VSpreadsheetStorage();
            SwingSpreadsheetFrame frame = new SwingSpreadsheetFrame(spreadsheet, storage);
            frame.setVisible(true);
        });
    }
}
