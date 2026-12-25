package com.bioskop.ui.swing;

import com.bioskop.util.AppException;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class UiUtil {
    private UiUtil() {}

    public static <T> void runAsync(Component parent, Callable<T> task, Consumer<T> onSuccess) {
        parent.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return task.call(); }
            @Override protected void done() {
                parent.setCursor(Cursor.getDefaultCursor());
                try {
                    onSuccess.accept(get());
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    error(parent, cause instanceof AppException ? cause.getMessage() : "Terjadi kesalahan: " + cause.getMessage());
                }
            }
        }.execute();
    }

    public static void runAsync(Component parent, Runnable task, Runnable onSuccess) {
        runAsync(parent, () -> { task.run(); return null; }, ignored -> onSuccess.run());
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "CinemaTix", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "CinemaTix - Perhatian", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Konfirmasi", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    public static void showTicketDialog(Component parent, String title, String content) {
        JTextArea area = new JTextArea(content, 18, 48);
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JOptionPane.showMessageDialog(parent, new JScrollPane(area), title, JOptionPane.PLAIN_MESSAGE);
    }

    public static JTable createTable(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setFont(Theme.body(13));
        t.getTableHeader().setFont(Theme.bodyBold(13));
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setFillsViewportHeight(true);
        t.setAutoCreateRowSorter(true);
        return t;
    }

    public static DefaultTableModel readOnlyModel(String... cols) {
        return new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
    }

    public static JPanel card(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setBackground(Theme.surface());
        p.setBorder(Theme.cardBorder());
        return p;
    }

    public static JPanel kpiCard(String label, String value, Color accent) {
        JPanel p = card(new BorderLayout(0, 6));
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(3, 0, 0, 0, accent),
                Theme.cardBorder()));
        JLabel lbl = new JLabel(label);
        lbl.setFont(Theme.body(12));
        lbl.setForeground(Theme.muted());
        JLabel val = new JLabel(value);
        val.setFont(Theme.heading(20));
        val.setForeground(Theme.text());
        p.add(lbl, BorderLayout.NORTH);
        p.add(val, BorderLayout.CENTER);
        return p;
    }

    public static JLabel sectionTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.heading(20));
        l.setForeground(Theme.text());
        return l;
    }
}