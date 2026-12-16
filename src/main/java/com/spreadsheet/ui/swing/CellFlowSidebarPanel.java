package com.spreadsheet.ui.swing;

import com.spreadsheet.model.Cell;
import com.spreadsheet.model.CellCoordinate;
import com.spreadsheet.model.Content;
import com.spreadsheet.model.RecalculationEvent;
import com.spreadsheet.model.Spreadsheet;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Right-hand CellFlow sidebar containing the Formula Inspector, Behind the Scenes telemetry,
 * and clickable Formula Cheat Sheet. Reads real state from {@link Spreadsheet}.
 */
public class CellFlowSidebarPanel extends JPanel {

    private static final int MAX_LOG_ENTRIES = 8;

    private final RoundedPanel inspectorCard = new RoundedPanel(new BorderLayout(0, 8));
    private final RoundedPanel behindScenesCard = new RoundedPanel(new BorderLayout(0, 8));
    private final RoundedPanel cheatSheetCard = new RoundedPanel(new BorderLayout(0, 8));

    private final JLabel inspectorTitle = new JLabel("Formula Inspector");
    private final JLabel selectedBadge = new JLabel("A1");
    private final JLabel typeBadge = new JLabel("EMPTY");
    private final JLabel originalValueLabel = new JLabel("(empty)");
    private final JLabel resultValueLabel = new JLabel("(empty)");
    private final JLabel referencesHeader = new JLabel("References (Inputs)");
    private final JPanel referencesChips = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 4));
    private final JLabel dependentsHeader = new JLabel("Dependents (Observers)");
    private final JPanel dependentsChips = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 4));

    private final JLabel behindTitle = new JLabel("Behind the Scenes");
    private final JLabel cacheStatusLabel = new JLabel("No formula cache");
    private final JLabel evalCountLabel = new JLabel("Evaluations: 0");
    private final JTextArea eventLogArea = new JTextArea(5, 24);

    private final JLabel cheatTitle = new JLabel("Formula Cheat Sheet");
    private final JLabel cheatHint = new JLabel("Click an example to insert into formula bar:");
    private final List<RoundedButton> cheatButtons;

    private final Deque<String> eventLog = new ArrayDeque<>();
    private final Consumer<CellCoordinate> onNavigateCell;
    private CellFlowTheme theme = CellFlowTheme.LIGHT;

    public CellFlowSidebarPanel(
            Consumer<CellCoordinate> onNavigateCell,
            Consumer<String> onInsertFormulaTemplate) {
        this.onNavigateCell = onNavigateCell;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setOpaque(false);
        setPreferredSize(new Dimension(330, 0));

        this.cheatButtons = List.of(
                createCheatButton("SUMA  =SUMA(A1:B3)", "=SUMA(A1:B3)", onInsertFormulaTemplate),
                createCheatButton("MIN   =MIN(A1;B1;10)", "=MIN(A1;B1;10)", onInsertFormulaTemplate),
                createCheatButton("MAX   =MAX(A1:B5)", "=MAX(A1:B5)", onInsertFormulaTemplate),
                createCheatButton("PROMEDIO  =PROMEDIO(C1:C3)", "=PROMEDIO(C1:C3)", onInsertFormulaTemplate)
        );

        buildInspectorCard();
        buildBehindScenesCard();
        buildCheatSheetCard();

        add(inspectorCard);
        add(Box.createVerticalStrut(10));
        add(behindScenesCard);
        add(Box.createVerticalStrut(10));
        add(cheatSheetCard);
        add(Box.createVerticalGlue());

        applyTheme(CellFlowTheme.LIGHT);
    }

    private void buildInspectorCard() {
        inspectorCard.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        inspectorCard.setAlignmentX(LEFT_ALIGNMENT);
        inspectorCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 290));

        JPanel header = new JPanel(new BorderLayout(6, 0));
        header.setOpaque(false);
        inspectorTitle.setFont(CellFlowTheme.UI_HEADING);

        JPanel badges = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        badges.setOpaque(false);
        selectedBadge.setFont(CellFlowTheme.UI_BODY_BOLD);
        selectedBadge.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
        selectedBadge.setOpaque(true);
        typeBadge.setFont(CellFlowTheme.UI_SMALL);
        typeBadge.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
        typeBadge.setOpaque(true);
        badges.add(selectedBadge);
        badges.add(typeBadge);

        header.add(inspectorTitle, BorderLayout.WEST);
        header.add(badges, BorderLayout.EAST);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        originalValueLabel.setFont(CellFlowTheme.MONO);
        resultValueLabel.setFont(CellFlowTheme.UI_BODY_BOLD);
        referencesHeader.setFont(CellFlowTheme.UI_SMALL);
        dependentsHeader.setFont(CellFlowTheme.UI_SMALL);
        referencesChips.setOpaque(false);
        dependentsChips.setOpaque(false);
        referencesChips.setAlignmentX(LEFT_ALIGNMENT);
        dependentsChips.setAlignmentX(LEFT_ALIGNMENT);

        body.add(makeFieldRow("Original", originalValueLabel));
        body.add(Box.createVerticalStrut(6));
        body.add(makeFieldRow("Result", resultValueLabel));
        body.add(Box.createVerticalStrut(8));
        body.add(referencesHeader);
        body.add(referencesChips);
        body.add(Box.createVerticalStrut(4));
        body.add(dependentsHeader);
        body.add(dependentsChips);

        inspectorCard.add(header, BorderLayout.NORTH);
        inspectorCard.add(body, BorderLayout.CENTER);
    }

    private void buildBehindScenesCard() {
        behindScenesCard.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        behindScenesCard.setAlignmentX(LEFT_ALIGNMENT);
        behindScenesCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 230));

        behindTitle.setFont(CellFlowTheme.UI_HEADING);

        JPanel metricsRow = new JPanel(new GridLayout(1, 2, 8, 0));
        metricsRow.setOpaque(false);
        cacheStatusLabel.setFont(CellFlowTheme.UI_SMALL);
        evalCountLabel.setFont(CellFlowTheme.UI_SMALL);
        metricsRow.add(cacheStatusLabel);
        metricsRow.add(evalCountLabel);

        eventLogArea.setEditable(false);
        eventLogArea.setLineWrap(true);
        eventLogArea.setWrapStyleWord(true);
        eventLogArea.setFont(CellFlowTheme.MONO_SMALL);
        eventLogArea.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        eventLogArea.setText("Waiting for cell edits or Try Magic...");

        JScrollPane logScroll = new JScrollPane(eventLogArea);
        logScroll.setBorder(BorderFactory.createEmptyBorder());
        logScroll.setPreferredSize(new Dimension(0, 105));

        JPanel center = new JPanel(new BorderLayout(0, 6));
        center.setOpaque(false);
        center.add(metricsRow, BorderLayout.NORTH);
        center.add(logScroll, BorderLayout.CENTER);

        behindScenesCard.add(behindTitle, BorderLayout.NORTH);
        behindScenesCard.add(center, BorderLayout.CENTER);
    }

    private void buildCheatSheetCard() {
        cheatSheetCard.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        cheatSheetCard.setAlignmentX(LEFT_ALIGNMENT);
        cheatSheetCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 220));

        cheatTitle.setFont(CellFlowTheme.UI_HEADING);
        cheatHint.setFont(CellFlowTheme.UI_SMALL);

        JPanel buttonsPanel = new JPanel(new GridLayout(4, 1, 0, 6));
        buttonsPanel.setOpaque(false);
        for (RoundedButton btn : cheatButtons) {
            buttonsPanel.add(btn);
        }

        JPanel header = new JPanel(new BorderLayout(0, 2));
        header.setOpaque(false);
        header.add(cheatTitle, BorderLayout.NORTH);
        header.add(cheatHint, BorderLayout.SOUTH);

        cheatSheetCard.add(header, BorderLayout.NORTH);
        cheatSheetCard.add(buttonsPanel, BorderLayout.CENTER);
    }

    private RoundedButton createCheatButton(
            String label,
            String template,
            Consumer<String> onInsertFormulaTemplate) {
        RoundedButton btn = new RoundedButton(label, RoundedButton.Variant.SECONDARY);
        btn.setFont(CellFlowTheme.MONO_SMALL);
        btn.setHorizontalAlignment(RoundedButton.LEFT);
        btn.addActionListener(e -> onInsertFormulaTemplate.accept(template));
        return btn;
    }

    private JPanel makeFieldRow(String caption, JLabel valueLabel) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        JLabel cap = new JLabel(caption + ":");
        cap.setFont(CellFlowTheme.UI_SMALL);
        cap.setPreferredSize(new Dimension(56, 18));
        row.add(cap, BorderLayout.WEST);
        row.add(valueLabel, BorderLayout.CENTER);
        return row;
    }

    public void inspectCell(Spreadsheet spreadsheet, CellCoordinate coord) {
        Cell cell = spreadsheet.getCell(coord);
        Content content = cell.getContent();

        selectedBadge.setText(coord.toString());
        if (content.isEmpty()) {
            typeBadge.setText("EMPTY");
        } else if (content.isFormula()) {
            typeBadge.setText("FORMULA");
        } else if (content.isNumeric()) {
            typeBadge.setText("NUMBER");
        } else {
            typeBadge.setText("TEXT");
        }

        String raw = cell.getRawContent();
        originalValueLabel.setText(raw.isEmpty() ? "(empty)" : raw);

        Optional<String> evalError = cell.getEvaluationError();
        if (evalError.isPresent()) {
            resultValueLabel.setText("#ERROR - " + evalError.get());
            resultValueLabel.setForeground(theme.errorText);
        } else {
            String display = cell.getDisplayValue();
            resultValueLabel.setText(display.isEmpty() ? "(empty)" : display);
            resultValueLabel.setForeground(theme.textPrimary);
        }

        populateCoordinateChips(referencesChips, cell.getDependencies(), RoundedButton.Variant.MINT);
        populateCoordinateChips(dependentsChips, spreadsheet.getDependents(coord), RoundedButton.Variant.SECONDARY);

        if (content.isFormula()) {
            boolean valid = content.isCacheValid();
            cacheStatusLabel.setText("Cache: " + (valid ? "VALID" : "INVALIDATED"));
            cacheStatusLabel.setForeground(valid ? theme.mintText : theme.errorText);
            evalCountLabel.setText("Evaluations: " + content.getEvaluationCount());
        } else {
            cacheStatusLabel.setText("Cache: N/A (static)");
            cacheStatusLabel.setForeground(theme.textMuted);
            evalCountLabel.setText("Observers: " + cell.getObserverCount());
        }

        revalidate();
        repaint();
    }

    public void recordRecalculation(RecalculationEvent event) {
        String entry;
        if (event.bulkLoad()) {
            entry = String.format("Loaded sheet -> evaluated %d formula(s) in topological order",
                    event.recalculatedCells().size());
        } else if (event.invalidatedCells().isEmpty()) {
            entry = String.format("Edited %s -> 0 downstream observers invalidated",
                    event.editedCell());
        } else {
            String inv = formatCoordList(event.invalidatedCells());
            String rec = formatCoordList(event.recalculatedCells());
            entry = String.format("Edited %s -> invalidated [%s] -> evaluated [%s]",
                    event.editedCell(), inv, rec);
        }
        eventLog.addFirst(entry);
        while (eventLog.size() > MAX_LOG_ENTRIES) {
            eventLog.removeLast();
        }
        eventLogArea.setText(String.join("\n", eventLog));
        eventLogArea.setCaretPosition(0);
    }

    public void applyTheme(CellFlowTheme theme) {
        this.theme = theme;
        inspectorCard.setColors(theme.surface, theme.border);
        behindScenesCard.setColors(theme.surface, theme.border);
        cheatSheetCard.setColors(theme.surface, theme.border);

        inspectorTitle.setForeground(theme.textPrimary);
        behindTitle.setForeground(theme.textPrimary);
        cheatTitle.setForeground(theme.textPrimary);
        cheatHint.setForeground(theme.textMuted);

        selectedBadge.setBackground(theme.accent);
        selectedBadge.setForeground(theme.accentText);
        typeBadge.setBackground(theme.lavenderBg);
        typeBadge.setForeground(theme.textPrimary);

        originalValueLabel.setForeground(theme.textPrimary);
        referencesHeader.setForeground(theme.textMuted);
        dependentsHeader.setForeground(theme.textMuted);
        evalCountLabel.setForeground(theme.textMuted);

        eventLogArea.setBackground(theme.appBg);
        eventLogArea.setForeground(theme.textPrimary);

        for (RoundedButton btn : cheatButtons) {
            btn.applyTheme(theme);
        }
        repaint();
    }

    private void populateCoordinateChips(
            JPanel container,
            Set<CellCoordinate> coords,
            RoundedButton.Variant variant) {
        container.removeAll();
        if (coords.isEmpty()) {
            JLabel none = new JLabel("None");
            none.setFont(CellFlowTheme.UI_SMALL);
            none.setForeground(theme.textMuted);
            container.add(none);
            return;
        }
        int limit = 8;
        int shown = 0;
        for (CellCoordinate coord : coords) {
            if (shown >= limit) {
                JLabel more = new JLabel("+" + (coords.size() - limit) + " more");
                more.setFont(CellFlowTheme.UI_SMALL);
                more.setForeground(theme.textMuted);
                container.add(more);
                break;
            }
            RoundedButton chip = new RoundedButton(coord.toString(), variant);
            chip.setFont(CellFlowTheme.MONO_SMALL);
            chip.setCornerRadius(10);
            chip.setMargin(new java.awt.Insets(2, 8, 2, 8));
            chip.applyTheme(theme);
            chip.addActionListener(e -> onNavigateCell.accept(coord));
            container.add(chip);
            shown++;
        }
    }

    private String formatCoordList(List<CellCoordinate> coords) {
        return coords.stream().map(CellCoordinate::toString).collect(Collectors.joining(", "));
    }
}
