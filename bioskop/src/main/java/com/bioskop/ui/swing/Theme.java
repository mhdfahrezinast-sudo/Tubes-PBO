package com.bioskop.ui.swing;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

public final class Theme {
    public static final Color GOLD = new Color(0xCFAB7A);
    public static final Color TEAL = new Color(0x006563);
    public static final Color TEAL_DARK = new Color(0x004B49);
    public static final Color DANGER = new Color(0xC0392B);
    public static final Color SUCCESS = new Color(0x1E8449);
    public static final Color WARNING = new Color(0xB9770E);

    private static boolean dark = true;

    private static final Set<String> INSTALLED_FONTS = Arrays.stream(
            GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames())
            .collect(Collectors.toSet());

    private Theme() {}

    public static boolean isDark() { return dark; }

    public static void apply(boolean useDark) {
        dark = useDark;
        try {
            UIManager.setLookAndFeel(dark ? new FlatDarkLaf() : new FlatLightLaf());
        } catch (UnsupportedLookAndFeelException e) {
            throw new IllegalStateException(e);
        }
        UIManager.put("Component.arc", 10);
        UIManager.put("Button.arc", 10);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("Component.focusColor", GOLD);
        UIManager.put("Button.default.background", TEAL);
        UIManager.put("Button.default.foreground", Color.WHITE);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.rowHeight", 34);
        UIManager.put("OptionPane.messageFont", body(13));
        UIManager.put("OptionPane.buttonFont", bodyBold(12));
        FlatLaf.updateUI();
    }

    public static void toggle(Runnable after) {
        apply(!dark);
        if (after != null) after.run();
    }

    public static Color bg() { return dark ? new Color(0x101417) : new Color(0xF5F6F7); }
    public static Color surface() { return dark ? new Color(0x181F23) : Color.WHITE; }
    public static Color surfaceAlt() { return dark ? new Color(0x202A30) : new Color(0xEDF1F2); }
    public static Color sidebar() { return dark ? new Color(0x0B1616) : TEAL_DARK; }
    public static Color text() { return dark ? new Color(0xF0F2F3) : new Color(0x1C2528); }
    public static Color muted() { return dark ? new Color(0x9BA6AB) : new Color(0x5E6C70); }
    public static Color border() { return dark ? new Color(0x2C383E) : new Color(0xDDE3E6); }

    private static String pick(String... candidates) {
        for (String c : candidates) if (INSTALLED_FONTS.contains(c)) return c;
        return "SansSerif";
    }

    public static Font brand(int size) { return new Font(pick("Cinzel", "Playfair Display", "Serif"), Font.BOLD, size); }
    public static Font heading(int size) { return new Font(pick("Plus Jakarta Sans", "Montserrat", "Segoe UI"), Font.BOLD, size); }
    public static Font body(int size) { return new Font(pick("Inter", "Roboto", "Segoe UI"), Font.PLAIN, size); }
    public static Font bodyBold(int size) { return new Font(pick("Inter", "Roboto", "Segoe UI"), Font.BOLD, size); }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border(), 1, true),
                BorderFactory.createEmptyBorder(16, 16, 16, 16));
    }

    public static JButton primaryButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(TEAL);
        b.setForeground(Color.WHITE);
        b.setFont(bodyBold(13));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static JButton goldButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(GOLD);
        b.setForeground(new Color(0x1A1A1A));
        b.setFont(bodyBold(13));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static JButton ghostButton(String text) {
        JButton b = new JButton(text);
        b.setFont(bodyBold(12));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }
}