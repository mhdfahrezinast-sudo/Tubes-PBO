package com.bioskop.ui.swing;

import com.bioskop.model.Kursi;

import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

public class SeatGridPanel extends JPanel {
    private final Set<Integer> selectedIds = new LinkedHashSet<>();
    private final JPanel gridContainer = new JPanel();
    private final Runnable onChange;

    public SeatGridPanel(Runnable onChange) {
        this.onChange = onChange;
        setLayout(new BorderLayout(0, 14));
        setOpaque(false);

        JLabel screen = new JLabel("LAYAR BIOSKOP", SwingConstants.CENTER);
        screen.setOpaque(true);
        screen.setBackground(Theme.TEAL);
        screen.setForeground(Color.WHITE);
        screen.setFont(Theme.heading(12));
        screen.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        add(screen, BorderLayout.NORTH);

        gridContainer.setOpaque(false);
        add(new JScrollPane(gridContainer), BorderLayout.CENTER);

        JPanel legend = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 4));
        legend.setOpaque(false);
        legend.add(legendChip("Tersedia", Theme.surfaceAlt()));
        legend.add(legendChip("Dipilih", Theme.GOLD));
        legend.add(legendChip("Terisi", Theme.DANGER));
        add(legend, BorderLayout.SOUTH);
    }

    private JPanel legendChip(String text, Color color) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        p.setOpaque(false);
        JPanel box = new JPanel();
        box.setPreferredSize(new Dimension(16, 16));
        box.setBackground(color);
        box.setBorder(BorderFactory.createLineBorder(Theme.border()));
        JLabel l = new JLabel(text);
        l.setFont(Theme.body(12));
        l.setForeground(Theme.text());
        p.add(box);
        p.add(l);
        return p;
    }

    public void load(List<Kursi> semua, List<Kursi> tersedia) {
        selectedIds.clear();
        gridContainer.removeAll();
        Set<Integer> free = tersedia.stream().map(Kursi::getIdKursi).collect(Collectors.toSet());
        TreeMap<Character, List<Kursi>> rows = new TreeMap<>();
        for (Kursi k : semua) rows.computeIfAbsent(k.getBaris(), x -> new ArrayList<>()).add(k);

        gridContainer.setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 5, 5, 5);
        int y = 0;
        for (var entry : rows.entrySet()) {
            entry.getValue().sort(Comparator.comparingInt(Kursi::getNomor));
            g.gridy = y;
            g.gridx = 0;
            JLabel rowLbl = new JLabel(String.valueOf(entry.getKey()));
            rowLbl.setFont(Theme.bodyBold(13));
            rowLbl.setForeground(Theme.GOLD);
            gridContainer.add(rowLbl, g);

            int x = 1;
            for (Kursi k : entry.getValue()) {
                boolean isFree = free.contains(k.getIdKursi());
                JToggleButton btn = new JToggleButton(k.getKode());
                btn.setPreferredSize(new Dimension(56, 38));
                btn.setFont(Theme.bodyBold(11));
                btn.setFocusPainted(false);
                btn.setEnabled(isFree);
                btn.putClientProperty("FlatLaf.style",
                        "disabledBackground: #C0392B; disabledText: #ffffff; selectedBackground: #CFAB7A; selectedForeground: #1A1A1A");
                btn.setBackground(isFree ? Theme.surfaceAlt() : Theme.DANGER);
                btn.setForeground(isFree ? Theme.text() : Color.WHITE);
                btn.addActionListener(e -> {
                    if (btn.isSelected()) {
                        selectedIds.add(k.getIdKursi());
                        btn.setBackground(Theme.GOLD);
                        btn.setForeground(new Color(0x1A1A1A));
                    } else {
                        selectedIds.remove(k.getIdKursi());
                        btn.setBackground(Theme.surfaceAlt());
                        btn.setForeground(Theme.text());
                    }
                    if (onChange != null) onChange.run();
                });
                g.gridx = x++;
                gridContainer.add(btn, g);
            }
            y++;
        }
        gridContainer.revalidate();
        gridContainer.repaint();
        if (onChange != null) onChange.run();
    }

    public List<Integer> getSelectedIds() { return new ArrayList<>(selectedIds); }
}