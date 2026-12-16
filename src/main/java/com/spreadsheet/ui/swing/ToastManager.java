package com.spreadsheet.ui.swing;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;

/**
 * Non-blocking pill toast overlay shown on JFrame's layered pane for friendly feedback.
 */
public class ToastManager {

    public enum Tone {
        MINT,
        VIOLET,
        ROSE
    }

    private final JFrame hostFrame;
    private RoundedPanel currentToast;
    private Timer dismissTimer;

    public ToastManager(JFrame hostFrame) {
        this.hostFrame = hostFrame;
    }

    public void showToast(String message, Tone tone, CellFlowTheme theme) {
        JLayeredPane layeredPane = hostFrame.getLayeredPane();
        if (currentToast != null) {
            layeredPane.remove(currentToast);
        }
        if (dismissTimer != null && dismissTimer.isRunning()) {
            dismissTimer.stop();
        }

        Color bg;
        Color border;
        Color fg;
        switch (tone) {
            case MINT -> {
                bg = theme.mintBg;
                border = theme.mintBorder;
                fg = theme.mintText;
            }
            case ROSE -> {
                bg = theme.errorBg;
                border = theme.errorText;
                fg = theme.errorText;
            }
            case VIOLET -> {
                bg = theme.lavenderBg;
                border = theme.accent;
                fg = theme.textPrimary;
            }
            default -> {
                bg = theme.surface;
                border = theme.border;
                fg = theme.textPrimary;
            }
        }

        RoundedPanel toast = new RoundedPanel(new BorderLayout(), 20);
        toast.setColors(bg, border);
        toast.setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));

        JLabel label = new JLabel(message);
        label.setFont(CellFlowTheme.UI_BODY_BOLD);
        label.setForeground(fg);
        toast.add(label, BorderLayout.CENTER);

        Dimension pref = toast.getPreferredSize();
        int width = Math.min(pref.width, Math.max(240, hostFrame.getWidth() - 48));
        int height = pref.height;
        int x = (hostFrame.getWidth() - width) / 2;
        int y = hostFrame.getHeight() - height - 56;
        toast.setBounds(Math.max(12, x), Math.max(12, y), width, height);

        currentToast = toast;
        layeredPane.add(toast, JLayeredPane.POPUP_LAYER);
        layeredPane.revalidate();
        layeredPane.repaint();

        dismissTimer = new Timer(2700, e -> hideToast());
        dismissTimer.setRepeats(false);
        dismissTimer.start();
    }

    private void hideToast() {
        if (currentToast != null) {
            JLayeredPane layeredPane = hostFrame.getLayeredPane();
            layeredPane.remove(currentToast);
            layeredPane.repaint();
            currentToast = null;
        }
    }
}
