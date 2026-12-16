package com.spreadsheet.ui.swing;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.util.List;

/**
 * Animated Oops Bar placed immediately beneath the formula bar for playful error recovery,
 * mint-green fix confirmation, and the CellFlow logo Easter egg.
 */
public class OopsBannerPanel extends RoundedPanel {

    private static final int[] SHAKE_OFFSETS = {8, -8, 6, -6, 4, -4, 2, -2, 0};
    private static final List<String> SUCCESS_HEADLINES = List.of(
            "Molt bé! You fixed it.",
            "Perfecte! Back in business.",
            "Look at you, debugging like a pro."
    );

    private enum Mode {
        HIDDEN,
        ERROR,
        SUCCESS,
        EASTER_EGG
    }

    private final JPanel shakeWrapper = new JPanel(new BorderLayout(12, 0));
    private final JPanel textColumn = new JPanel(new BorderLayout(0, 2));
    private final JLabel headlineLabel = new JLabel();
    private final JLabel detailLabel = new JLabel();
    private final RoundedButton tryAgainButton = new RoundedButton("Try Again", RoundedButton.Variant.SECONDARY);
    private final RoundedButton dismissButton = new RoundedButton("Dismiss", RoundedButton.Variant.GHOST);

    private final Timer shakeTimer;
    private final Timer autoDismissTimer;
    private int shakeStep = 0;
    private int successIndex = 0;
    private Mode currentMode = Mode.HIDDEN;
    private CellFlowTheme theme = CellFlowTheme.LIGHT;

    public OopsBannerPanel(Runnable onTryAgain) {
        super(new BorderLayout(), 14);
        setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        setVisible(false);

        shakeWrapper.setOpaque(false);
        textColumn.setOpaque(false);

        headlineLabel.setFont(CellFlowTheme.UI_BODY_BOLD);
        detailLabel.setFont(CellFlowTheme.UI_SMALL);
        textColumn.add(headlineLabel, BorderLayout.NORTH);
        textColumn.add(detailLabel, BorderLayout.SOUTH);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        tryAgainButton.setCornerRadius(12);
        dismissButton.setCornerRadius(12);
        tryAgainButton.addActionListener(e -> {
            if (onTryAgain != null) {
                onTryAgain.run();
            }
        });
        dismissButton.addActionListener(e -> hideBanner());
        actions.add(tryAgainButton);
        actions.add(dismissButton);

        shakeWrapper.add(textColumn, BorderLayout.CENTER);
        shakeWrapper.add(actions, BorderLayout.EAST);
        add(shakeWrapper, BorderLayout.CENTER);

        shakeTimer = new Timer(26, e -> stepShake());
        autoDismissTimer = new Timer(3000, e -> hideBanner());
        autoDismissTimer.setRepeats(false);

        applyTheme(CellFlowTheme.LIGHT);
    }

    public void showError(ErrorFeedbackMapper.ErrorFeedback feedback) {
        autoDismissTimer.stop();
        currentMode = Mode.ERROR;
        headlineLabel.setText(feedback.playfulHeadline());
        detailLabel.setText(feedback.technicalDetail() + "  —  Tip: " + feedback.helpfulCorrection());
        tryAgainButton.setVisible(true);
        dismissButton.setVisible(true);
        applyTheme(theme);
        setVisible(true);
        triggerShake();
        revalidate();
        repaint();
    }

    public void showSuccessFixed(String detailText) {
        shakeTimer.stop();
        shakeWrapper.setBorder(BorderFactory.createEmptyBorder());
        currentMode = Mode.SUCCESS;
        String headline = SUCCESS_HEADLINES.get(successIndex % SUCCESS_HEADLINES.size());
        successIndex++;
        headlineLabel.setText(headline);
        detailLabel.setText(detailText);
        tryAgainButton.setVisible(false);
        dismissButton.setVisible(false);
        applyTheme(theme);
        setVisible(true);
        autoDismissTimer.restart();
        revalidate();
        repaint();
    }

    public void showEasterEgg() {
        shakeTimer.stop();
        shakeWrapper.setBorder(BorderFactory.createEmptyBorder());
        currentMode = Mode.EASTER_EGG;
        headlineLabel.setText("Fet amb Java, cafè i una mica de màgia.");
        detailLabel.setText("CellFlow — University Software Engineering Edition");
        tryAgainButton.setVisible(false);
        dismissButton.setVisible(true);
        applyTheme(theme);
        setVisible(true);
        autoDismissTimer.setInitialDelay(4200);
        autoDismissTimer.restart();
        revalidate();
        repaint();
    }

    public void hideBanner() {
        shakeTimer.stop();
        autoDismissTimer.stop();
        shakeWrapper.setBorder(BorderFactory.createEmptyBorder());
        currentMode = Mode.HIDDEN;
        setVisible(false);
        revalidate();
        repaint();
    }

    public boolean isShowingError() {
        return currentMode == Mode.ERROR && isVisible();
    }

    public void applyTheme(CellFlowTheme theme) {
        this.theme = theme;
        switch (currentMode) {
            case ERROR -> {
                Color bg = theme.dark ? new Color(0x3B, 0x1A, 0x24) : new Color(0xFF, 0xF1, 0xF2);
                Color border = theme.dark ? new Color(0xF4, 0x3F, 0x5E) : new Color(0xFB, 0x71, 0x85);
                setColors(bg, border);
                headlineLabel.setForeground(theme.errorText);
                detailLabel.setForeground(theme.textPrimary);
            }
            case SUCCESS -> {
                setColors(theme.mintBg, theme.mintBorder);
                headlineLabel.setForeground(theme.mintText);
                detailLabel.setForeground(theme.textPrimary);
            }
            case EASTER_EGG -> {
                setColors(theme.lavenderBg, theme.accent);
                headlineLabel.setForeground(theme.accent);
                detailLabel.setForeground(theme.textPrimary);
            }
            case HIDDEN -> setColors(theme.surface, theme.border);
        }
        tryAgainButton.applyTheme(theme);
        dismissButton.applyTheme(theme);
        repaint();
    }

    private void triggerShake() {
        shakeStep = 0;
        if (!shakeTimer.isRunning()) {
            shakeTimer.start();
        }
    }

    private void stepShake() {
        if (shakeStep >= SHAKE_OFFSETS.length) {
            shakeWrapper.setBorder(BorderFactory.createEmptyBorder());
            shakeTimer.stop();
            return;
        }
        int offset = SHAKE_OFFSETS[shakeStep++];
        int left = Math.max(0, 8 + offset);
        int right = Math.max(0, 8 - offset);
        shakeWrapper.setBorder(BorderFactory.createEmptyBorder(0, left, 0, right));
        revalidate();
        repaint();
    }
}
