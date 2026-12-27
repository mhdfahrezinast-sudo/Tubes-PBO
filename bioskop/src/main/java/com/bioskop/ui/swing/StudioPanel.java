package com.bioskop.ui.swing;

import com.bioskop.enums.Role;
import com.bioskop.model.*;
import com.bioskop.service.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/** Ubah/hapus studio dan tambah/hapus kursi. Studio baru ditambahkan dari halaman Daerah & Cabang. */
class StudioPanel extends JPanel {
    private final AdministratorService svc;
    private final JComboBox<CabangBioskop> cabang = new JComboBox<>();
    private final DefaultTableModel model = UiUtil.readOnlyModel("ID", "Studio", "Jumlah Kursi");
    private final JTable tabel = UiUtil.createTable(model);

    StudioPanel(AdministratorService svc) {
        super(new BorderLayout());
        this.svc = svc;
        add(Bagian.halaman(cabang, tabel,
                Bagian.tombol("Hapus Studio", this::hapus), Bagian.tombol("Ubah Nama", this::ubah),
                Bagian.tombol("Hapus Kursi", this::hapusKursi), Bagian.tombol("Tambah Kursi", this::tambahKursi)));
        cabang.addActionListener(e -> muatStudio());
    }

    void muat() {
        UiUtil.runAsync(this, svc::daftarCabang, l -> { cabang.removeAllItems(); l.forEach(cabang::addItem); });
    }

    private void muatStudio() {
        CabangBioskop c = (CabangBioskop) cabang.getSelectedItem();
        model.setRowCount(0);
        if (c == null) return;
        UiUtil.runAsync(this, () -> svc.daftarStudio(c.getIdCabang()).stream()
                .map(s -> new Object[]{s.getIdStudio(), s.getNamaStudio(), svc.daftarKursi(s.getIdStudio()).size()}).toList(),
                baris -> { model.setRowCount(0); baris.forEach(model::addRow); });
    }

    private void ubah() {
        Integer id = Bagian.terpilih(this, tabel);
        if (id == null) return;
        String n = JOptionPane.showInputDialog(this, "Nama studio baru:");
        if (n != null) UiUtil.runAsync(this, () -> svc.ubahStudio(id, n), this::muatStudio);
    }

    private void hapus() {
        Integer id = Bagian.terpilih(this, tabel);
        if (id != null && UiUtil.confirm(this, "Hapus studio #" + id + " beserta kursinya?"))
            UiUtil.runAsync(this, () -> svc.hapusStudio(id), this::muatStudio);
    }

    private void tambahKursi() {
        Integer id = Bagian.terpilih(this, tabel);
        if (id == null) return;
        JTextField b = new JTextField("6"), k = new JTextField("8");
        if (Bagian.form(this, "Tambah Kursi", "Jumlah baris (total)", b, "Kursi per baris", k))
            UiUtil.runAsync(this, () -> svc.tambahKursi(id, Integer.parseInt(b.getText().trim()), Integer.parseInt(k.getText().trim())),
                    n -> { UiUtil.info(this, n + " kursi ditambahkan."); muatStudio(); });
    }

    private void hapusKursi() {
        Integer id = Bagian.terpilih(this, tabel);
        if (id == null) return;
        UiUtil.runAsync(this, () -> svc.daftarKursi(id), l -> {
            JComboBox<String> kb = new JComboBox<>(l.stream().map(Kursi::getKode).toArray(String[]::new));
            if (!l.isEmpty() && Bagian.form(this, "Hapus Kursi", "Kursi", kb))
                UiUtil.runAsync(this, () -> svc.hapusKursi(l.get(kb.getSelectedIndex()).getIdKursi()), this::muatStudio);
        });
    }
}
