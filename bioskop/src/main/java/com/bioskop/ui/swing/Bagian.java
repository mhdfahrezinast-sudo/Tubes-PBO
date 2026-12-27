package com.bioskop.ui.swing;

import com.bioskop.enums.Role;
import com.bioskop.model.*;
import com.bioskop.service.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/** Potongan layar yang dipakai beberapa halaman admin. */
final class Bagian {
    static JPanel halaman(JComponent atas, JTable tabel, JButton... tombol) {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        if (atas != null) p.add(atas, BorderLayout.NORTH);
        p.add(new JScrollPane(tabel), BorderLayout.CENTER);
        JPanel b = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        for (JButton x : tombol) b.add(x);
        p.add(b, BorderLayout.SOUTH);
        return p;
    }
    static JButton tombol(String teks, Runnable aksi) {
        JButton b = Theme.ghostButton(teks);
        b.addActionListener(e -> aksi.run());
        return b;
    }
    static boolean form(Component induk, String judul, Object... isi) {
        JPanel f = new JPanel(new GridLayout(0, 1, 4, 4));
        for (Object o : isi) f.add(o instanceof String s ? new JLabel(s) : (JComponent) o);
        return JOptionPane.showConfirmDialog(induk, f, judul, JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION;
    }
    static Integer terpilih(Component induk, JTable t) {
        int r = t.getSelectedRow();
        if (r < 0) { UiUtil.error(induk, "Pilih data di tabel dulu."); return null; }
        return (Integer) t.getValueAt(t.convertRowIndexToModel(r), 0);
    }
}
