package com.bioskop.ui.swing;

import com.bioskop.enums.Role;
import com.bioskop.model.*;
import com.bioskop.service.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

class AkunPanel extends JPanel {
    private final AkunService svc = new AkunService();
    private final AdministratorService admin = new AdministratorService(null);
    private final JComboBox<Role> peran = new JComboBox<>(Role.values());
    private final DefaultTableModel model = UiUtil.readOnlyModel("ID", "Nama", "Email", "No HP", "ID Cabang");
    private final JTable tabel = UiUtil.createTable(model);
    private List<AkunService.Akun> data = List.of();

    AkunPanel() {
        super(new BorderLayout());
        add(Bagian.halaman(peran, tabel,
                Bagian.tombol("Hapus", this::hapus), Bagian.tombol("Ubah", () -> isi(false)), Bagian.tombol("Tambah", () -> isi(true))));
        peran.addActionListener(e -> muat());
    }

    void muat() {
        Role r = (Role) peran.getSelectedItem();
        UiUtil.runAsync(this, () -> svc.daftar(r), l -> {
            data = l;
            model.setRowCount(0);
            for (var a : l) model.addRow(new Object[]{a.id(), a.nama(), a.email(), a.noHp(), a.idCabang() == 0 ? "" : a.idCabang()});
        });
    }

    private void isi(boolean baru) {
        Role r = (Role) peran.getSelectedItem();
        Integer id = baru ? Integer.valueOf(0) : Bagian.terpilih(this, tabel);
        if (id == null) return;
        var lama = data.stream().filter(a -> a.id() == id).findFirst().orElse(null);
        UiUtil.runAsync(this, admin::daftarCabang, cabang -> {
            JTextField n = new JTextField(lama == null ? "" : lama.nama()), e = new JTextField(lama == null ? "" : lama.email());
            JTextField hp = new JTextField(lama == null || lama.noHp() == null ? "" : lama.noHp());
            JPasswordField pw = new JPasswordField();
            JComboBox<CabangBioskop> cb = new JComboBox<>(cabang.toArray(new CabangBioskop[0]));
            if (lama != null) cabang.stream().filter(c -> c.getIdCabang() == lama.idCabang()).forEach(cb::setSelectedItem);
            java.util.List<Object> isi = new java.util.ArrayList<>(java.util.List.of("Nama", n, "Email", e,
                    baru ? "Password" : "Password baru (kosong = tetap)", pw));
            if (r == Role.PELANGGAN) { isi.add("No HP"); isi.add(hp); }
            if (r == Role.KASIR) { isi.add("Cabang"); isi.add(cb); }
            if (Bagian.form(this, baru ? "Tambah Akun" : "Ubah Akun", isi.toArray()))
                UiUtil.runAsync(this, () -> svc.simpan(r, id, n.getText(), e.getText(), new String(pw.getPassword()), hp.getText(),
                        r == Role.KASIR ? ((CabangBioskop) cb.getSelectedItem()).getIdCabang() : 0), this::muat);
        });
    }

    private void hapus() {
        Integer id = Bagian.terpilih(this, tabel);
        if (id != null && UiUtil.confirm(this, "Hapus akun #" + id + "?"))
            UiUtil.runAsync(this, () -> svc.hapus((Role) peran.getSelectedItem(), id), this::muat);
    }
}
