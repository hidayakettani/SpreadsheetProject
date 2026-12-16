package com.spreadsheet.ui.swing;

import com.spreadsheet.exception.SpreadsheetException;
import com.spreadsheet.model.Cell;
import com.spreadsheet.model.CellCoordinate;
import com.spreadsheet.model.RecalculationEvent;
import com.spreadsheet.model.Spreadsheet;
import com.spreadsheet.storage.SpreadsheetStorage;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultCellEditor;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellEditor;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * CellFlow: modern, playful Java Swing graphical interface sharing the core
 * {@link Spreadsheet} model and {@link SpreadsheetStorage} service.
 */
public class SwingSpreadsheetFrame extends JFrame {

    private final Spreadsheet spreadsheet;
    private final SpreadsheetStorage storage;
    private final SpreadsheetClipboardService clipboardService;
    private final SpreadsheetTableModel tableModel;
    private final JTable gridTable;
    private final JTable rowHeaderTable;
    private final JScrollPane gridScrollPane;

    private final JPanel rootContainer = new JPanel(new BorderLayout(10, 10));
    private final RoundedPanel headerBar = new RoundedPanel(new BorderLayout(12, 0), 18);
    private final RoundedPanel formulaBarCard = new RoundedPanel(new BorderLayout(8, 0), 16);
    private final OopsBannerPanel oopsBanner;
    private final JPanel statusBar = new JPanel(new BorderLayout());

    private final JLabel brandTitle = new JLabel("CellFlow");
    private final JLabel brandSubtitle = new JLabel("Spreadsheets, but make it fun.");
    private final JLabel selectedCellBadge = new JLabel("A1");
    private final JLabel fxLabel = new JLabel("fx");
    private final JTextField formulaField = new JTextField();
    private final JLabel statusLabel = new JLabel("All good. No drama, just data.");

    private final RoundedButton tryMagicButton = new RoundedButton("Try Magic", RoundedButton.Variant.PRIMARY);
    private final RoundedButton newButton = new RoundedButton("New", RoundedButton.Variant.SECONDARY);
    private final RoundedButton loadButton = new RoundedButton("Load S2V", RoundedButton.Variant.SECONDARY);
    private final RoundedButton saveButton = new RoundedButton("Save S2V", RoundedButton.Variant.SECONDARY);
    private final RoundedButton clearButton = new RoundedButton("Clear", RoundedButton.Variant.GHOST);
    private final RoundedButton showDepsButton = new RoundedButton("Show Dependencies", RoundedButton.Variant.MINT);
    private final RoundedButton themeToggleButton = new RoundedButton("Dark Mode", RoundedButton.Variant.GHOST);
    private final RoundedButton applyButton = new RoundedButton("Apply", RoundedButton.Variant.PRIMARY);

    private final CellFlowSidebarPanel sidebarPanel;
    private final ToastManager toastManager;

    private final Map<CellCoordinate, Float> glowIntensities = new HashMap<>();
    private final Map<CellCoordinate, Float> sparkleIntensities = new HashMap<>();
    private final Timer animationTimer;

    private CellFlowTheme theme = CellFlowTheme.LIGHT;
    private boolean showDependencies = true;
    private boolean formulaBarHighlightedAsError = false;
    private boolean preserveFormulaInputOnSelectionSync = false;
    private CellCoordinate pendingErrorCoordinate = null;
    private int logoClickCount = 0;
    private final Timer logoClickResetTimer;

    private Set<CellCoordinate> activeReferences = Collections.emptySet();
    private Set<CellCoordinate> activeDependents = Collections.emptySet();

    public SwingSpreadsheetFrame(Spreadsheet spreadsheet, SpreadsheetStorage storage) {
        super("CellFlow - Java 21 Spreadsheet");
        this.spreadsheet = Objects.requireNonNull(spreadsheet, "Spreadsheet cannot be null");
        this.storage = Objects.requireNonNull(storage, "Storage cannot be null");
        this.clipboardService = new SpreadsheetClipboardService(spreadsheet);
        this.toastManager = new ToastManager(this);

        this.oopsBanner = new OopsBannerPanel(this::focusFormulaBarForRetry);

        this.tableModel = new SpreadsheetTableModel(
                spreadsheet,
                this::onModelStatus,
                msg -> {
                    // Handled richly through EditOutcomeListener below
                });
        this.tableModel.setEditOutcomeListener(new SpreadsheetTableModel.EditOutcomeListener() {
            @Override
            public void onEditSuccess(CellCoordinate coord) {
                handleSuccessfulEdit(coord);
            }

            @Override
            public void onEditFailure(CellCoordinate coord, String attemptedInput, RuntimeException error) {
                handleRejectedEdit(coord, attemptedInput, error);
            }
        });

        this.sidebarPanel = new CellFlowSidebarPanel(
                this::selectCellAndScroll,
                this::insertFormulaTemplate);

        this.gridTable = createGridTable();
        this.rowHeaderTable = createRowHeaderTable();
        this.gridScrollPane = createScrollableGrid();

        this.animationTimer = new Timer(25, e -> stepAnimations());
        this.logoClickResetTimer = new Timer(2500, e -> logoClickCount = 0);
        this.logoClickResetTimer.setRepeats(false);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1240, 780);
        setMinimumSize(new Dimension(960, 620));
        setLocationRelativeTo(null);

        assembleLayout();
        registerShortcuts();
        registerSpreadsheetListener();

        showDepsButton.setActiveToggle(true);
        applyTheme(CellFlowTheme.LIGHT);

        gridTable.changeSelection(0, 0, false, false);
        refreshSelectionContext();
    }

    private void assembleLayout() {
        rootContainer.setBorder(BorderFactory.createEmptyBorder(12, 14, 10, 14));

        JPanel topStack = new JPanel();
        topStack.setLayout(new BoxLayout(topStack, BoxLayout.Y_AXIS));
        topStack.setOpaque(false);

        headerBar.setAlignmentX(LEFT_ALIGNMENT);
        formulaBarCard.setAlignmentX(LEFT_ALIGNMENT);
        oopsBanner.setAlignmentX(LEFT_ALIGNMENT);

        topStack.add(buildHeaderBar());
        topStack.add(Box.createVerticalStrut(8));
        topStack.add(buildFormulaBar());
        topStack.add(Box.createVerticalStrut(6));
        topStack.add(oopsBanner);

        RoundedPanel gridCard = new RoundedPanel(new BorderLayout(), 16);
        gridCard.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        gridCard.add(gridScrollPane, BorderLayout.CENTER);
        gridCard.setName("gridCard");

        JPanel centerWorkspace = new JPanel(new BorderLayout(12, 0));
        centerWorkspace.setOpaque(false);
        centerWorkspace.add(gridCard, BorderLayout.CENTER);
        centerWorkspace.add(sidebarPanel, BorderLayout.EAST);

        statusBar.setOpaque(false);
        statusBar.setBorder(BorderFactory.createEmptyBorder(2, 4, 0, 4));
        statusLabel.setFont(CellFlowTheme.UI_SMALL);
        statusBar.add(statusLabel, BorderLayout.WEST);

        rootContainer.add(topStack, BorderLayout.NORTH);
        rootContainer.add(centerWorkspace, BorderLayout.CENTER);
        rootContainer.add(statusBar, BorderLayout.SOUTH);
        setContentPane(rootContainer);
    }

    private RoundedPanel buildHeaderBar() {
        headerBar.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        JPanel brandBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brandBox.setOpaque(false);
        brandBox.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        brandBox.setToolTipText("CellFlow");

        JPanel logoBadge = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(theme.accent);
                g2.fillRoundRect(0, 0, 32, 32, 10, 10);
                g2.setColor(theme.mintBg);
                g2.fillRoundRect(6, 6, 9, 9, 3, 3);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(17, 6, 9, 9, 3, 3);
                g2.fillRoundRect(6, 17, 9, 9, 3, 3);
                g2.setColor(theme.mintBorder);
                g2.fillRoundRect(17, 17, 9, 9, 3, 3);
                g2.dispose();
            }
        };
        logoBadge.setOpaque(false);
        logoBadge.setPreferredSize(new Dimension(32, 32));

        MouseAdapter easterEggListener = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                handleLogoClick();
            }
        };
        brandBox.addMouseListener(easterEggListener);
        logoBadge.addMouseListener(easterEggListener);

        JPanel titleText = new JPanel(new BorderLayout(0, 1));
        titleText.setOpaque(false);
        brandTitle.setFont(CellFlowTheme.UI_TITLE);
        brandSubtitle.setFont(CellFlowTheme.UI_SMALL);
        titleText.add(brandTitle, BorderLayout.NORTH);
        titleText.add(brandSubtitle, BorderLayout.SOUTH);

        brandBox.add(logoBadge);
        brandBox.add(titleText);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        actions.setOpaque(false);

        tryMagicButton.addActionListener(e -> handleTryMagic());
        newButton.addActionListener(e -> handleNew());
        loadButton.addActionListener(e -> handleLoad());
        saveButton.addActionListener(e -> handleSave());
        clearButton.addActionListener(e -> handleClearCell());
        showDepsButton.addActionListener(e -> toggleShowDependencies());
        themeToggleButton.addActionListener(e -> toggleTheme());

        actions.add(tryMagicButton);
        actions.add(newButton);
        actions.add(loadButton);
        actions.add(saveButton);
        actions.add(clearButton);
        actions.add(showDepsButton);
        actions.add(themeToggleButton);

        headerBar.add(brandBox, BorderLayout.WEST);
        headerBar.add(actions, BorderLayout.EAST);
        return headerBar;
    }

    private RoundedPanel buildFormulaBar() {
        formulaBarCard.setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 10));

        JPanel leftBadges = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftBadges.setOpaque(false);

        selectedCellBadge.setFont(CellFlowTheme.UI_BODY_BOLD);
        selectedCellBadge.setHorizontalAlignment(SwingConstants.CENTER);
        selectedCellBadge.setOpaque(true);
        selectedCellBadge.setPreferredSize(new Dimension(54, 28));

        fxLabel.setFont(CellFlowTheme.MONO);
        leftBadges.add(selectedCellBadge);
        leftBadges.add(fxLabel);

        formulaField.setFont(CellFlowTheme.MONO);
        formulaField.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        formulaField.addActionListener(e -> applyFormulaBarEdit());

        applyButton.addActionListener(e -> applyFormulaBarEdit());

        formulaBarCard.add(leftBadges, BorderLayout.WEST);
        formulaBarCard.add(formulaField, BorderLayout.CENTER);
        formulaBarCard.add(applyButton, BorderLayout.EAST);
        return formulaBarCard;
    }

    private JTable createGridTable() {
        JTable table = new JTable(tableModel) {
            @Override
            public Component prepareEditor(TableCellEditor editor, int row, int column) {
                Component comp = super.prepareEditor(editor, row, column);
                if (comp instanceof JTextField textField) {
                    textField.setFont(CellFlowTheme.MONO);
                    textField.setBackground(theme.surface);
                    textField.setForeground(theme.textPrimary);
                    textField.setCaretColor(theme.accent);
                    textField.setText(tableModel.getOriginalContentAt(row, column));
                    textField.selectAll();
                }
                return comp;
            }
        };
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setRowHeight(28);
        table.setIntercellSpacing(new Dimension(1, 1));
        table.setCellSelectionEnabled(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_INTERVAL_SELECTION);
        table.getColumnModel().getSelectionModel().setSelectionMode(ListSelectionModel.SINGLE_INTERVAL_SELECTION);
        table.setFont(CellFlowTheme.UI_BODY);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 30));

        DefaultCellEditor editor = new DefaultCellEditor(new JTextField());
        editor.setClickCountToStart(2);
        table.setDefaultEditor(Object.class, editor);

        table.setDefaultRenderer(Object.class, new CellFlowGridRenderer());

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                refreshSelectionContext();
            }
        });
        table.getColumnModel().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                refreshSelectionContext();
            }
        });

        for (int i = 0; i < table.getColumnModel().getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(92);
        }

        return table;
    }

    private JScrollPane createScrollableGrid() {
        JScrollPane scrollPane = new JScrollPane(gridTable);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setRowHeaderView(rowHeaderTable);
        scrollPane.setCorner(JScrollPane.UPPER_LEFT_CORNER, rowHeaderTable.getTableHeader());
        return scrollPane;
    }

    private JTable createRowHeaderTable() {
        AbstractTableModel rowHeaderModel = new AbstractTableModel() {
            @Override
            public int getRowCount() {
                return tableModel.getRowCount();
            }

            @Override
            public int getColumnCount() {
                return 1;
            }

            @Override
            public String getColumnName(int column) {
                return "#";
            }

            @Override
            public Object getValueAt(int rowIndex, int columnIndex) {
                return rowIndex + 1;
            }
        };

        JTable rowHeader = new JTable(rowHeaderModel);
        rowHeader.setPreferredScrollableViewportSize(new Dimension(48, 0));
        rowHeader.setRowHeight(gridTable.getRowHeight());
        rowHeader.setFocusable(false);
        rowHeader.setEnabled(false);
        rowHeader.getColumnModel().getColumn(0).setPreferredWidth(48);

        rowHeader.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        table, value, false, false, row, column);
                label.setHorizontalAlignment(SwingConstants.CENTER);
                label.setFont(CellFlowTheme.UI_SMALL);
                label.setBackground(theme.headerBg);
                label.setForeground(theme.headerText);
                label.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 1, theme.gridLine));
                return label;
            }
        });

        tableModel.addTableModelListener(e -> rowHeaderModel.fireTableDataChanged());
        return rowHeader;
    }

    private void registerShortcuts() {
        int menuMask = getToolkit().getMenuShortcutKeyMaskEx();
        JComponent root = getRootPane();

        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_O, menuMask), "loadS2V");
        root.getActionMap().put("loadS2V", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleLoad();
            }
        });

        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_S, menuMask), "saveS2V");
        root.getActionMap().put("saveS2V", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleSave();
            }
        });

        // Register grid clipboard and Delete shortcuts on WHEN_FOCUSED so JTextField in the formula bar
        // keeps standard text editing Ctrl+C / Ctrl+V / Ctrl+X / Ctrl+A behavior intact.
        gridTable.getInputMap(JComponent.WHEN_FOCUSED)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_C, menuMask), "copySelection");
        gridTable.getActionMap().put("copySelection", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleCopySelection();
            }
        });

        gridTable.getInputMap(JComponent.WHEN_FOCUSED)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_X, menuMask), "cutSelection");
        gridTable.getActionMap().put("cutSelection", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleCutSelection();
            }
        });

        gridTable.getInputMap(JComponent.WHEN_FOCUSED)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_V, menuMask), "pasteSelection");
        gridTable.getActionMap().put("pasteSelection", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handlePasteSelection();
            }
        });

        gridTable.getInputMap(JComponent.WHEN_FOCUSED)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "clearCell");
        gridTable.getActionMap().put("clearCell", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleClearSelection();
            }
        });
    }

    private void registerSpreadsheetListener() {
        spreadsheet.addChangeListener(event -> SwingUtilities.invokeLater(() -> {
            sidebarPanel.recordRecalculation(event);
            triggerGlow(event);
            refreshSelectionContext();
        }));
    }

    private void triggerGlow(RecalculationEvent event) {
        for (CellCoordinate coord : event.recalculatedCells()) {
            glowIntensities.put(coord, 1.0f);
        }
        if (event.editedCell() != null && !event.recalculatedCells().isEmpty()) {
            glowIntensities.putIfAbsent(event.editedCell(), 0.7f);
        }
        ensureAnimationRunning();
        gridTable.repaint();
    }

    private void triggerSparkle(CellCoordinate coord) {
        sparkleIntensities.put(coord, 1.0f);
        ensureAnimationRunning();
        gridTable.repaint();
    }

    private void ensureAnimationRunning() {
        if ((!glowIntensities.isEmpty() || !sparkleIntensities.isEmpty()) && !animationTimer.isRunning()) {
            animationTimer.start();
        }
    }

    private void stepAnimations() {
        fadeMap(glowIntensities, 0.04f);
        fadeMap(sparkleIntensities, 0.035f);
        if (glowIntensities.isEmpty() && sparkleIntensities.isEmpty()) {
            animationTimer.stop();
        }
        gridTable.repaint();
    }

    private void fadeMap(Map<CellCoordinate, Float> map, float step) {
        Iterator<Map.Entry<CellCoordinate, Float>> it = map.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<CellCoordinate, Float> entry = it.next();
            float next = entry.getValue() - step;
            if (next <= 0f) {
                it.remove();
            } else {
                entry.setValue(next);
            }
        }
    }

    private void refreshSelectionContext() {
        int row = gridTable.getSelectedRow();
        int col = gridTable.getSelectedColumn();
        if (row < 0 || col < 0) {
            return;
        }
        CellCoordinate coord = tableModel.toCoordinate(row, col);
        selectedCellBadge.setText(coord.toString());

        if (!preserveFormulaInputOnSelectionSync) {
            formulaField.setText(spreadsheet.getOriginalContent(coord));
            setFormulaBarErrorHighlight(false);
        }

        Cell cell = spreadsheet.getCell(coord);
        activeReferences = cell.getDependencies();
        activeDependents = spreadsheet.getDependents(coord);

        sidebarPanel.inspectCell(spreadsheet, coord);

        Optional<String> evalErr = cell.getEvaluationError();
        if (evalErr.isPresent()) {
            setStatus(coord + " error: " + evalErr.get(), true);
        }
        gridTable.repaint();
    }

    private void selectCellAndScroll(CellCoordinate coord) {
        int row = coord.getRow() - 1;
        int col = coord.getColumn() - 1;
        if (row < tableModel.getRowCount() && col < tableModel.getColumnCount()) {
            gridTable.changeSelection(row, col, false, false);
            gridTable.scrollRectToVisible(gridTable.getCellRect(row, col, true));
            gridTable.requestFocusInWindow();
        }
    }

    private void insertFormulaTemplate(String template) {
        formulaField.setText(template);
        formulaField.requestFocusInWindow();
        formulaField.select(template.indexOf('(') + 1, template.length() - 1);
    }

    private void applyFormulaBarEdit() {
        int row = gridTable.getSelectedRow();
        int col = gridTable.getSelectedColumn();
        if (row < 0 || col < 0) {
            return;
        }
        tableModel.setValueAt(formulaField.getText(), row, col);
        refreshSelectionContext();
    }

    private void handleSuccessfulEdit(CellCoordinate coord) {
        preserveFormulaInputOnSelectionSync = false;
        Optional<String> evalErr = spreadsheet.getEvaluationError(coord);
        if (evalErr.isPresent()) {
            pendingErrorCoordinate = coord;
            setFormulaBarErrorHighlight(true);
            oopsBanner.showError(ErrorFeedbackMapper.fromErrorMessage(evalErr.get()));
            setStatus(coord + " evaluation error: " + evalErr.get(), true);
            return;
        }

        setFormulaBarErrorHighlight(false);
        if (pendingErrorCoordinate != null && pendingErrorCoordinate.equals(coord)) {
            pendingErrorCoordinate = null;
            oopsBanner.showSuccessFixed("Cell " + coord + " now evaluates to " + formatResultPreview(coord) + ".");
            triggerSparkle(coord);
            toastManager.showToast("Molt bé! Back in business.", ToastManager.Tone.MINT, theme);
        } else if (oopsBanner.isShowingError()) {
            oopsBanner.hideBanner();
        }
    }

    private void handleRejectedEdit(CellCoordinate coord, String attemptedInput, RuntimeException error) {
        preserveFormulaInputOnSelectionSync = true;
        pendingErrorCoordinate = coord;
        formulaField.setText(attemptedInput);
        setFormulaBarErrorHighlight(true);

        ErrorFeedbackMapper.ErrorFeedback feedback = ErrorFeedbackMapper.fromException(error);
        oopsBanner.showError(feedback);
        setStatus(feedback.playfulHeadline() + " " + feedback.technicalDetail(), true);
        SwingUtilities.invokeLater(() -> preserveFormulaInputOnSelectionSync = false);
    }

    private String formatResultPreview(CellCoordinate coord) {
        String display = spreadsheet.getDisplayValue(coord);
        return display.isEmpty() ? "(empty)" : display;
    }

    private void focusFormulaBarForRetry() {
        formulaField.requestFocusInWindow();
        formulaField.setCaretPosition(formulaField.getText().length());
    }

    private void handleCopySelection() {
        SelectionBounds bounds = getSelectionBounds();
        if (bounds == null) {
            return;
        }
        Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
        clipboardService.copySelection(bounds.topLeft(), bounds.rows(), bounds.cols(), clipboard);
        String label = (bounds.rows() == 1 && bounds.cols() == 1)
                ? bounds.topLeft().toString()
                : bounds.rows() + "x" + bounds.cols() + " cells from " + bounds.topLeft();
        setStatus("Copied " + label + " to clipboard.", false);
        toastManager.showToast("Copied " + label + ".", ToastManager.Tone.VIOLET, theme);
    }

    private void handleCutSelection() {
        SelectionBounds bounds = getSelectionBounds();
        if (bounds == null) {
            return;
        }
        Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
        clipboardService.cutSelection(bounds.topLeft(), bounds.rows(), bounds.cols(), clipboard);
        tableModel.fireTableDataChanged();
        refreshSelectionContext();
        toastManager.showToast("Cut selection to clipboard.", ToastManager.Tone.VIOLET, theme);
    }

    private void handlePasteSelection() {
        SelectionBounds bounds = getSelectionBounds();
        if (bounds == null) {
            return;
        }
        Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
        SpreadsheetClipboardService.PasteResult result = clipboardService.pasteFromClipboard(
                bounds.topLeft(), bounds.rows(), bounds.cols(), clipboard);

        if (result.pastedCells() == 0 && !result.hasError()) {
            return;
        }

        tableModel.refreshStructureAndData();
        resizeGridColumns();
        int rowIdx = bounds.topLeft().getRow() - 1;
        int colIdx = bounds.topLeft().getColumn() - 1;
        int endRow = Math.min(tableModel.getRowCount() - 1, rowIdx + Math.max(0, result.targetRows() - 1));
        int endCol = Math.min(tableModel.getColumnCount() - 1, colIdx + Math.max(0, result.targetCols() - 1));
        gridTable.setRowSelectionInterval(rowIdx, endRow);
        gridTable.setColumnSelectionInterval(colIdx, endCol);

        if (result.hasError()) {
            ErrorFeedbackMapper.ErrorFeedback feedback = ErrorFeedbackMapper.fromException(result.error());
            oopsBanner.showError(feedback);
            setStatus("Paste issue at " + result.failedCoordinate() + ": " + feedback.technicalDetail(), true);
        } else {
            if (oopsBanner.isShowingError()) {
                oopsBanner.hideBanner();
            }
            setStatus("Pasted " + result.pastedCells() + " cell(s) starting at " + bounds.topLeft() + ".", false);
            toastManager.showToast("Pasted " + result.pastedCells() + " cell(s).", ToastManager.Tone.MINT, theme);
        }
        refreshSelectionContext();
    }

    private void handleClearSelection() {
        SelectionBounds bounds = getSelectionBounds();
        if (bounds == null) {
            return;
        }
        for (int r = 0; r < bounds.rows(); r++) {
            for (int c = 0; c < bounds.cols(); c++) {
                CellCoordinate coord = new CellCoordinate(
                        bounds.topLeft().getRow() + r,
                        bounds.topLeft().getColumn() + c);
                spreadsheet.clearCell(coord);
            }
        }
        tableModel.fireTableDataChanged();
        refreshSelectionContext();
        setStatus("Cleared selection.", false);
    }

    private void handleClearCell() {
        handleClearSelection();
    }

    private SelectionBounds getSelectionBounds() {
        int[] rows = gridTable.getSelectedRows();
        int[] cols = gridTable.getSelectedColumns();
        if (rows.length == 0 || cols.length == 0) {
            return null;
        }
        int minRow = rows[0];
        int maxRow = rows[rows.length - 1];
        int minCol = cols[0];
        int maxCol = cols[cols.length - 1];
        return new SelectionBounds(
                new CellCoordinate(minRow + 1, minCol + 1),
                maxRow - minRow + 1,
                maxCol - minCol + 1);
    }

    private void handleNew() {
        pendingErrorCoordinate = null;
        setFormulaBarErrorHighlight(false);
        oopsBanner.hideBanner();
        spreadsheet.replaceAll(new HashMap<>());
        tableModel.refreshStructureAndData();
        resizeGridColumns();
        gridTable.changeSelection(0, 0, false, false);
        refreshSelectionContext();
        setStatus("All good. No drama, just data.", false);
        toastManager.showToast("Fresh sheet ready. Let's build something cool.", ToastManager.Tone.VIOLET, theme);
    }

    private void handleTryMagic() {
        pendingErrorCoordinate = null;
        setFormulaBarErrorHighlight(false);
        oopsBanner.hideBanner();

        Map<CellCoordinate, String> demo = new LinkedHashMap<>();
        demo.put(CellCoordinate.parse("A1"), "Module");
        demo.put(CellCoordinate.parse("B1"), "Q1");
        demo.put(CellCoordinate.parse("C1"), "Q2");
        demo.put(CellCoordinate.parse("D1"), "Q3");
        demo.put(CellCoordinate.parse("E1"), "Total");
        demo.put(CellCoordinate.parse("F1"), "Avg");

        demo.put(CellCoordinate.parse("A2"), "Domain");
        demo.put(CellCoordinate.parse("B2"), "18");
        demo.put(CellCoordinate.parse("C2"), "22");
        demo.put(CellCoordinate.parse("D2"), "20");
        demo.put(CellCoordinate.parse("E2"), "=SUMA(B2:D2)");
        demo.put(CellCoordinate.parse("F2"), "=PROMEDIO(B2:D2)");

        demo.put(CellCoordinate.parse("A3"), "Parser");
        demo.put(CellCoordinate.parse("B3"), "25");
        demo.put(CellCoordinate.parse("C3"), "30");
        demo.put(CellCoordinate.parse("D3"), "29");
        demo.put(CellCoordinate.parse("E3"), "=SUMA(B3:D3)");
        demo.put(CellCoordinate.parse("F3"), "=PROMEDIO(B3:D3)");

        demo.put(CellCoordinate.parse("A4"), "Observer");
        demo.put(CellCoordinate.parse("B4"), "15");
        demo.put(CellCoordinate.parse("C4"), "19");
        demo.put(CellCoordinate.parse("D4"), "26");
        demo.put(CellCoordinate.parse("E4"), "=SUMA(B4:D4)");
        demo.put(CellCoordinate.parse("F4"), "=PROMEDIO(B4:D4)");

        demo.put(CellCoordinate.parse("A6"), "Max Total");
        demo.put(CellCoordinate.parse("B6"), "=MAX(E2:E4)");
        demo.put(CellCoordinate.parse("C6"), "Min Total");
        demo.put(CellCoordinate.parse("D6"), "=MIN(E2:E4)");
        demo.put(CellCoordinate.parse("E6"), "Grand Sum");
        demo.put(CellCoordinate.parse("F6"), "=SUMA(E2:E4)");

        demo.put(CellCoordinate.parse("A8"), "Complex");
        demo.put(CellCoordinate.parse("B8"), "=1+B2*((SUMA(B2:D4;PROMEDIO(E2:E4);C2;27)/4)+(D3-D4))");

        spreadsheet.replaceAll(demo);
        tableModel.refreshStructureAndData();
        resizeGridColumns();
        if (!showDependencies) {
            toggleShowDependencies();
        }
        selectCellAndScroll(CellCoordinate.parse("B8"));
        setStatus("Demo loaded. Try editing B2 to watch live Observer propagation.", false);
        toastManager.showToast("Watch the magic happen.", ToastManager.Tone.MINT, theme);
    }

    private void handleLoad() {
        JFileChooser chooser = new JFileChooser(new File("."));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        try {
            pendingErrorCoordinate = null;
            setFormulaBarErrorHighlight(false);
            oopsBanner.hideBanner();
            storage.loadInto(spreadsheet, file.toPath());
            tableModel.refreshStructureAndData();
            resizeGridColumns();
            if (tableModel.getRowCount() > 0 && tableModel.getColumnCount() > 0) {
                gridTable.changeSelection(0, 0, false, false);
            }
            refreshSelectionContext();
            setStatus("Loaded " + file.getName() + " successfully.", false);
            toastManager.showToast("Loaded " + file.getName() + " — all good.", ToastManager.Tone.MINT, theme);
        } catch (SpreadsheetException ex) {
            oopsBanner.showError(ErrorFeedbackMapper.fromException(ex));
            setStatus("Load error: " + ex.getMessage(), true);
        }
    }

    private void handleSave() {
        JFileChooser chooser = new JFileChooser(new File("."));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        try {
            storage.save(spreadsheet, file.toPath());
            setStatus("Saved to " + file.getName() + ".", false);
            toastManager.showToast("Saved " + file.getName() + " — no drama, just data.", ToastManager.Tone.MINT, theme);
        } catch (SpreadsheetException ex) {
            oopsBanner.showError(ErrorFeedbackMapper.fromException(ex));
            setStatus("Save error: " + ex.getMessage(), true);
        }
    }

    private void handleLogoClick() {
        logoClickCount++;
        logoClickResetTimer.restart();
        if (logoClickCount >= 5) {
            logoClickCount = 0;
            logoClickResetTimer.stop();
            oopsBanner.showEasterEgg();
            toastManager.showToast("Fet amb Java, cafè i una mica de màgia.", ToastManager.Tone.VIOLET, theme);
        }
    }

    private void toggleShowDependencies() {
        showDependencies = !showDependencies;
        showDepsButton.setActiveToggle(showDependencies);
        gridTable.repaint();
    }

    private void toggleTheme() {
        CellFlowTheme next = theme.dark ? CellFlowTheme.LIGHT : CellFlowTheme.DARK;
        themeToggleButton.setText(next.dark ? "Light Mode" : "Dark Mode");
        applyTheme(next);
    }

    private void setFormulaBarErrorHighlight(boolean error) {
        this.formulaBarHighlightedAsError = error;
        if (error) {
            Color border = theme.dark ? new Color(0xF4, 0x3F, 0x5E) : new Color(0xFB, 0x71, 0x85);
            Color fill = theme.dark ? new Color(0x2D, 0x18, 0x24) : new Color(0xFF, 0xF5, 0xF6);
            formulaBarCard.setColors(fill, border);
            formulaField.setBackground(fill);
        } else {
            formulaBarCard.setColors(theme.surface, theme.border);
            formulaField.setBackground(theme.surface);
        }
        formulaBarCard.repaint();
    }

    private void applyTheme(CellFlowTheme newTheme) {
        this.theme = newTheme;

        rootContainer.setBackground(theme.appBg);
        headerBar.setColors(theme.lavenderBg, theme.border);
        setFormulaBarErrorHighlight(formulaBarHighlightedAsError);
        oopsBanner.applyTheme(theme);

        for (Component c : rootContainer.getComponents()) {
            if (c instanceof JPanel panel) {
                for (Component inner : panel.getComponents()) {
                    if (inner instanceof RoundedPanel card && "gridCard".equals(card.getName())) {
                        card.setColors(theme.surface, theme.border);
                    }
                }
            }
        }

        brandTitle.setForeground(theme.textPrimary);
        brandSubtitle.setForeground(theme.textMuted);
        selectedCellBadge.setBackground(theme.accent);
        selectedCellBadge.setForeground(theme.accentText);
        fxLabel.setForeground(theme.accent);

        formulaField.setForeground(theme.textPrimary);
        formulaField.setCaretColor(theme.accent);

        statusLabel.setForeground(theme.textMuted);

        gridTable.setBackground(theme.surface);
        gridTable.setForeground(theme.textPrimary);
        gridTable.setGridColor(theme.gridLine);
        gridTable.setSelectionBackground(theme.selectedCellBg);
        gridTable.setSelectionForeground(theme.textPrimary);

        JTableHeader colHeader = gridTable.getTableHeader();
        colHeader.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        table, value, false, false, row, column);
                label.setHorizontalAlignment(SwingConstants.CENTER);
                label.setFont(CellFlowTheme.UI_BODY_BOLD);
                label.setBackground(theme.headerBg);
                label.setForeground(theme.headerText);
                label.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 1, theme.gridLine));
                return label;
            }
        });
        colHeader.setBackground(theme.headerBg);
        rowHeaderTable.getTableHeader().setBackground(theme.headerBg);
        rowHeaderTable.getTableHeader().setForeground(theme.headerText);
        gridScrollPane.getViewport().setBackground(theme.surface);

        tryMagicButton.applyTheme(theme);
        newButton.applyTheme(theme);
        loadButton.applyTheme(theme);
        saveButton.applyTheme(theme);
        clearButton.applyTheme(theme);
        showDepsButton.applyTheme(theme);
        themeToggleButton.applyTheme(theme);
        applyButton.applyTheme(theme);

        sidebarPanel.applyTheme(theme);
        refreshSelectionContext();
        repaint();
    }

    private void resizeGridColumns() {
        for (int i = 0; i < gridTable.getColumnModel().getColumnCount(); i++) {
            gridTable.getColumnModel().getColumn(i).setPreferredWidth(92);
        }
    }

    private void onModelStatus(String message) {
        setStatus("All good. No drama, just data. (" + message + ")", false);
    }

    private void setStatus(String message, boolean isError) {
        statusLabel.setForeground(isError ? theme.errorText : theme.textMuted);
        statusLabel.setText(message);
    }

    private record SelectionBounds(CellCoordinate topLeft, int rows, int cols) {
    }

    private class CellFlowGridRenderer extends DefaultTableCellRenderer {

        private float currentSparkle = 0f;

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);

            CellCoordinate coord = tableModel.toCoordinate(row, column);
            Cell cell = spreadsheet.getCell(coord);
            String text = value == null ? "" : value.toString();

            label.setFont(cell.getContent().isFormula() ? CellFlowTheme.UI_BODY_BOLD : CellFlowTheme.UI_BODY);
            label.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));

            boolean isError = cell.getEvaluationError().isPresent();
            if (isError) {
                label.setHorizontalAlignment(SwingConstants.CENTER);
            } else if (cell.getContent().isNumeric() || (cell.getContent().isFormula() && !text.isEmpty())) {
                label.setHorizontalAlignment(SwingConstants.RIGHT);
            } else {
                label.setHorizontalAlignment(SwingConstants.LEFT);
            }

            Color bg = (row % 2 == 1) ? theme.zebraRowBg : theme.surface;
            Color fg = theme.textPrimary;
            Color cellBorderColor = null;
            int borderThickness = 1;

            if (isError) {
                bg = theme.errorBg;
                fg = theme.errorText;
            } else if (showDependencies && activeReferences.contains(coord)) {
                bg = theme.refCellBg;
                cellBorderColor = theme.mintBorder;
            } else if (showDependencies && activeDependents.contains(coord)) {
                bg = theme.depCellBg;
                cellBorderColor = theme.depCellBorder;
            }

            Float glow = glowIntensities.get(coord);
            if (glow != null && glow > 0f && !isError) {
                bg = CellFlowTheme.blend(bg, theme.mintHover, glow * 0.85f);
                cellBorderColor = theme.mintBorder;
            }

            Float sparkle = sparkleIntensities.get(coord);
            currentSparkle = (sparkle != null && sparkle > 0f && !isError) ? sparkle : 0f;
            if (currentSparkle > 0f) {
                bg = CellFlowTheme.blend(bg, theme.mintBg, currentSparkle * 0.65f);
                cellBorderColor = theme.mintBorder;
            }

            if (isSelected) {
                bg = theme.selectedCellBg;
                cellBorderColor = theme.accent;
                borderThickness = 2;
            }

            label.setBackground(bg);
            label.setForeground(fg);
            if (cellBorderColor != null) {
                label.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(cellBorderColor, borderThickness),
                        BorderFactory.createEmptyBorder(0, 7, 0, 7)));
            }
            return label;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (currentSparkle <= 0f) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int alpha = Math.min(255, Math.max(0, Math.round(currentSparkle * 220)));
            Color starColor = new Color(
                    theme.mintBorder.getRed(),
                    theme.mintBorder.getGreen(),
                    theme.mintBorder.getBlue(),
                    alpha);
            Color accentStar = new Color(
                    theme.accent.getRed(),
                    theme.accent.getGreen(),
                    theme.accent.getBlue(),
                    alpha);
            drawSparkleStar(g2, 10, 8, 4.5f * (0.7f + 0.3f * currentSparkle), starColor);
            drawSparkleStar(g2, getWidth() - 12, getHeight() - 8, 3.5f * (0.7f + 0.3f * currentSparkle), accentStar);
            g2.dispose();
        }

        private void drawSparkleStar(Graphics2D g2, int cx, int cy, float radius, Color color) {
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int r = Math.max(2, Math.round(radius));
            g2.drawLine(cx - r, cy, cx + r, cy);
            g2.drawLine(cx, cy - r, cx, cy + r);
            int diag = Math.max(1, Math.round(radius * 0.45f));
            g2.drawLine(cx - diag, cy - diag, cx + diag, cy + diag);
            g2.drawLine(cx - diag, cy + diag, cx + diag, cy - diag);
        }
    }
}
