package com.spreadsheet.ui.swing;

import javax.swing.JButton;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Modern rounded button with smooth animated hover transitions.
 */
public class RoundedButton extends JButton {

    public enum Variant {
        PRIMARY,
        SECONDARY,
        MINT,
        GHOST
    }

    private Variant variant;
    private CellFlowTheme theme = CellFlowTheme.LIGHT;
    private int cornerRadius = 14;
    private float hoverProgress = 0f;
    private boolean hovered = false;
    private boolean activeToggle = false;
    private final Timer hoverTimer;

    public RoundedButton(String text, Variant variant) {
        super(text);
        this.variant = variant;
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setFont(CellFlowTheme.UI_BODY_BOLD);
        setMargin(new Insets(7, 14, 7, 14));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        hoverTimer = new Timer(16, e -> {
            float target = hovered ? 1f : 0f;
            float diff = target - hoverProgress;
            if (Math.abs(diff) < 0.08f) {
                hoverProgress = target;
                ((Timer) e.getSource()).stop();
            } else {
                hoverProgress += diff * 0.28f;
            }
            repaint();
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                if (!hoverTimer.isRunning()) {
                    hoverTimer.start();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                if (!hoverTimer.isRunning()) {
                    hoverTimer.start();
                }
            }
        });
    }

    public void setCornerRadius(int cornerRadius) {
        this.cornerRadius = cornerRadius;
        repaint();
    }

    public void setVariant(Variant variant) {
        this.variant = variant;
        applyTheme(theme);
    }

    public void setActiveToggle(boolean activeToggle) {
        this.activeToggle = activeToggle;
        applyTheme(theme);
    }

    public boolean isActiveToggle() {
        return activeToggle;
    }

    public void applyTheme(CellFlowTheme theme) {
        this.theme = theme;
        setForeground(resolveForeground());
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        Color bg = CellFlowTheme.blend(resolveBaseBg(), resolveHoverBg(), hoverProgress);
        if (getModel().isPressed()) {
            bg = CellFlowTheme.blend(bg, theme.accent, 0.18f);
        }

        g2.setColor(bg);
        g2.fillRoundRect(0, 0, w, h, cornerRadius, cornerRadius);

        if (variant == Variant.GHOST || variant == Variant.SECONDARY) {
            g2.setColor(activeToggle ? theme.accent : theme.border);
            g2.drawRoundRect(0, 0, w - 1, h - 1, cornerRadius, cornerRadius);
        } else if (variant == Variant.MINT) {
            g2.setColor(theme.mintBorder);
            g2.drawRoundRect(0, 0, w - 1, h - 1, cornerRadius, cornerRadius);
        }

        g2.dispose();
        super.paintComponent(g);
    }

    private Color resolveBaseBg() {
        if (activeToggle) {
            return theme.accent;
        }
        return switch (variant) {
            case PRIMARY -> theme.accent;
            case SECONDARY -> theme.secondaryBg;
            case MINT -> theme.mintBg;
            case GHOST -> theme.surface;
        };
    }

    private Color resolveHoverBg() {
        if (activeToggle) {
            return theme.accentHover;
        }
        return switch (variant) {
            case PRIMARY -> theme.accentHover;
            case SECONDARY -> theme.secondaryHover;
            case MINT -> theme.mintHover;
            case GHOST -> theme.lavenderBg;
        };
    }

    private Color resolveForeground() {
        if (activeToggle) {
            return theme.accentText;
        }
        return switch (variant) {
            case PRIMARY -> theme.accentText;
            case MINT -> theme.mintText;
            case SECONDARY, GHOST -> theme.textPrimary;
        };
    }
}
