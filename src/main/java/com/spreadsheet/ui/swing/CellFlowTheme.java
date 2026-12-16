package com.spreadsheet.ui.swing;

import java.awt.Color;
import java.awt.Font;

/**
 * Light and dark color palettes and typography tokens for CellFlow.
 */
public final class CellFlowTheme {

    public static final CellFlowTheme LIGHT = new CellFlowTheme(
            false,
            new Color(0xF8, 0xF7, 0xFC), // appBg - off-white
            new Color(0xFF, 0xFF, 0xFF), // surface - card white
            new Color(0xF2, 0xEE, 0xFC), // lavenderBg - soft lavender header
            new Color(0xE6, 0xDF, 0xF7), // border - soft lavender border
            new Color(0x1E, 0x1B, 0x2E), // textPrimary
            new Color(0x6D, 0x67, 0x84), // textMuted
            new Color(0x7C, 0x3A, 0xED), // accent - violet
            new Color(0x6D, 0x28, 0xD9), // accentHover
            new Color(0xFF, 0xFF, 0xFF), // accentText
            new Color(0xEB, 0xE5, 0xFC), // secondaryBg
            new Color(0xDF, 0xD6, 0xFA), // secondaryHover
            new Color(0xD1, 0xFA, 0xE5), // mintBg - pastel mint
            new Color(0xA7, 0xF3, 0xD0), // mintHover
            new Color(0x06, 0x5F, 0x46), // mintText
            new Color(0x10, 0xB9, 0x81), // mintBorder / glow
            new Color(0xED, 0xE9, 0xFE), // selectedCellBg
            new Color(0xDC, 0xFC, 0xE7), // refCellBg (dependencies)
            new Color(0xE0, 0xE7, 0xFF), // depCellBg (observers)
            new Color(0x63, 0x66, 0xF1), // depCellBorder
            new Color(0xFE, 0xE2, 0xE2), // errorBg
            new Color(0xDC, 0x26, 0x26), // errorText
            new Color(0xEF, 0xEC, 0xF6), // gridLine
            new Color(0xF5, 0xF2, 0xFD), // headerBg
            new Color(0x4C, 0x45, 0x68), // headerText
            new Color(0xFA, 0xF9, 0xFE)  // zebraRowBg
    );

    public static final CellFlowTheme DARK = new CellFlowTheme(
            true,
            new Color(0x13, 0x11, 0x1C), // appBg
            new Color(0x1C, 0x18, 0x29), // surface
            new Color(0x23, 0x1E, 0x34), // lavenderBg
            new Color(0x34, 0x2D, 0x4D), // border
            new Color(0xF3, 0xF1, 0xFA), // textPrimary
            new Color(0xA1, 0x99, 0xBC), // textMuted
            new Color(0x8B, 0x5C, 0xF6), // accent
            new Color(0xA7, 0x8B, 0xFA), // accentHover
            new Color(0xFF, 0xFF, 0xFF), // accentText
            new Color(0x2A, 0x24, 0x40), // secondaryBg
            new Color(0x37, 0x2F, 0x52), // secondaryHover
            new Color(0x12, 0x3A, 0x31), // mintBg
            new Color(0x17, 0x4B, 0x3F), // mintHover
            new Color(0x6E, 0xE7, 0xB7), // mintText
            new Color(0x34, 0xD3, 0x99), // mintBorder / glow
            new Color(0x32, 0x26, 0x59), // selectedCellBg
            new Color(0x12, 0x3A, 0x2F), // refCellBg
            new Color(0x1E, 0x27, 0x4C), // depCellBg
            new Color(0x81, 0x8C, 0xF8), // depCellBorder
            new Color(0x3E, 0x1A, 0x24), // errorBg
            new Color(0xFC, 0xA5, 0xA5), // errorText
            new Color(0x2B, 0x25, 0x40), // gridLine
            new Color(0x21, 0x1C, 0x32), // headerBg
            new Color(0xC8, 0xC1, 0xDF), // headerText
            new Color(0x19, 0x15, 0x24)  // zebraRowBg
    );

    public static final Font UI_TITLE = new Font("Segoe UI", Font.BOLD, 18);
    public static final Font UI_HEADING = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font UI_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font UI_BODY_BOLD = new Font("Segoe UI", Font.BOLD, 12);
    public static final Font UI_SMALL = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font MONO = new Font("Consolas", Font.PLAIN, 13);
    public static final Font MONO_SMALL = new Font("Consolas", Font.PLAIN, 11);

    public final boolean dark;
    public final Color appBg;
    public final Color surface;
    public final Color lavenderBg;
    public final Color border;
    public final Color textPrimary;
    public final Color textMuted;
    public final Color accent;
    public final Color accentHover;
    public final Color accentText;
    public final Color secondaryBg;
    public final Color secondaryHover;
    public final Color mintBg;
    public final Color mintHover;
    public final Color mintText;
    public final Color mintBorder;
    public final Color selectedCellBg;
    public final Color refCellBg;
    public final Color depCellBg;
    public final Color depCellBorder;
    public final Color errorBg;
    public final Color errorText;
    public final Color gridLine;
    public final Color headerBg;
    public final Color headerText;
    public final Color zebraRowBg;

    private CellFlowTheme(
            boolean dark,
            Color appBg,
            Color surface,
            Color lavenderBg,
            Color border,
            Color textPrimary,
            Color textMuted,
            Color accent,
            Color accentHover,
            Color accentText,
            Color secondaryBg,
            Color secondaryHover,
            Color mintBg,
            Color mintHover,
            Color mintText,
            Color mintBorder,
            Color selectedCellBg,
            Color refCellBg,
            Color depCellBg,
            Color depCellBorder,
            Color errorBg,
            Color errorText,
            Color gridLine,
            Color headerBg,
            Color headerText,
            Color zebraRowBg) {
        this.dark = dark;
        this.appBg = appBg;
        this.surface = surface;
        this.lavenderBg = lavenderBg;
        this.border = border;
        this.textPrimary = textPrimary;
        this.textMuted = textMuted;
        this.accent = accent;
        this.accentHover = accentHover;
        this.accentText = accentText;
        this.secondaryBg = secondaryBg;
        this.secondaryHover = secondaryHover;
        this.mintBg = mintBg;
        this.mintHover = mintHover;
        this.mintText = mintText;
        this.mintBorder = mintBorder;
        this.selectedCellBg = selectedCellBg;
        this.refCellBg = refCellBg;
        this.depCellBg = depCellBg;
        this.depCellBorder = depCellBorder;
        this.errorBg = errorBg;
        this.errorText = errorText;
        this.gridLine = gridLine;
        this.headerBg = headerBg;
        this.headerText = headerText;
        this.zebraRowBg = zebraRowBg;
    }

    public static Color blend(Color from, Color to, float t) {
        float clamped = Math.max(0f, Math.min(1f, t));
        int r = Math.round(from.getRed() + (to.getRed() - from.getRed()) * clamped);
        int g = Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * clamped);
        int b = Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * clamped);
        int a = Math.round(from.getAlpha() + (to.getAlpha() - from.getAlpha()) * clamped);
        return new Color(r, g, b, a);
    }
}
