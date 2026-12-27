package com.bioskop.ui.swing;

import com.bioskop.enums.Role;
import com.bioskop.model.*;
import com.bioskop.service.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

class TransaksiPanel extends JPanel {
    private final TransaksiService svc = new TransaksiService();
    private final DefaultTableModel model = UiUtil.readOnlyModel("ID", "Waktu", "Pelanggan", "Total", "Status");
    private final JTable tabel = UiUtil.createTable(model);

    TransaksiPanel() {
        super(new BorderLayout());
        add(Bagian.halaman(null, tabel,
                Bagian.tombol("Hapus (BATAL)", () -> aksi("Hapus", svc::hapus)),
                Bagian.tombol("Batalkan (PENDING)", () -> aksi("Batalkan", svc::batalkan))));
    }

    void muat() {
        UiUtil.runAsync(this, svc::daftar, l -> {
            model.setRowCount(0);
            for (var b : l) model.addRow(new Object[]{b.id(), b.waktu(), b.pelanggan(), b.total(), b.status()});
        });
    }

    private void aksi(String nama, java.util.function.IntConsumer kerja) {
        Integer id = Bagian.terpilih(this, tabel);
        if (id != null && UiUtil.confirm(this, nama + " pesanan #" + id + "?"))
            UiUtil.runAsync(this, () -> kerja.accept(id), this::muat);
    }
}
