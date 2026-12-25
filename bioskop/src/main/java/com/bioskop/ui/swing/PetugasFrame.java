package com.bioskop.ui.swing;

import com.bioskop.model.MenuSnack;
import com.bioskop.model.PesananSnack;
import com.bioskop.model.PetugasMakanan;
import com.bioskop.service.PetugasMakananService;
import com.bioskop.util.Format;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;

public class PetugasFrame extends BaseDashboardFrame {
    private final PetugasMakananService svc;
    private final DefaultTableModel antrianModel = UiUtil.readOnlyModel("ID", "Pemesanan", "Menu", "Jumlah", "Subtotal", "Status");
    private final JTable antrianTable = UiUtil.createTable(antrianModel);
    private final DefaultTableModel menuModel = UiUtil.readOnlyModel("ID", "Nama Snack", "Harga", "Stok");
    private final JTable menuTable = UiUtil.createTable(menuModel);
    private List<MenuSnack> menuData = List.of();

    public PetugasFrame(PetugasMakanan user) {
        super(user, "Petugas Makanan");
        this.svc = new PetugasMakananService(user);
        addPage("antrian", "Antrian Snack", buildAntrianPage(), this::loadAntrian);
        addPage("menu", "Kelola Menu", buildMenuPage(), this::loadMenu);
        showPage("antrian");
    }

    private JComponent buildAntrianPage() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setOpaque(false);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UiUtil.sectionTitle("Antrian Pesanan Snack (LUNAS)"), BorderLayout.WEST);
        JButton ref = Theme.ghostButton("Muat Ulang");
        ref.addActionListener(e -> loadAntrian());
        top.add(ref, BorderLayout.EAST);

        JButton next = Theme.primaryButton("Majukan Status (DIPESAN -> DIPROSES -> SELESAI)");
        next.addActionListener(e -> {
            int r = antrianTable.getSelectedRow();
            if (r < 0) { UiUtil.error(this, "Pilih pesanan snack dulu."); return; }
            int id = (int) antrianModel.getValueAt(antrianTable.convertRowIndexToModel(r), 0);
            UiUtil.runAsync(this, () -> svc.prosesPesananSnack(id), s -> {
                UiUtil.info(this, "Status snack #" + id + " menjadi: " + s.getStatus());
                loadAntrian();
            });
        });

        p.add(top, BorderLayout.NORTH);
        p.add(new JScrollPane(antrianTable), BorderLayout.CENTER);
        p.add(next, BorderLayout.SOUTH);
        return p;
    }

    private JComponent buildMenuPage() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setOpaque(false);
        p.add(UiUtil.sectionTitle("Kelola Menu Snack"), BorderLayout.NORTH);
        p.add(new JScrollPane(menuTable), BorderLayout.CENTER);

        JPanel acts = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acts.setOpaque(false);
        JButton add = Theme.primaryButton("Tambah");
        add.addActionListener(e -> formMenu(null));
        JButton edit = Theme.goldButton("Ubah");
        edit.addActionListener(e -> {
            MenuSnack m = selectedMenu();
            if (m != null) formMenu(m);
        });
        JButton del = Theme.ghostButton("Hapus");
        del.addActionListener(e -> {
            MenuSnack m = selectedMenu();
            if (m != null && UiUtil.confirm(this, "Hapus menu " + m.getNamaSnack() + "?"))
                UiUtil.runAsync(this, () -> svc.hapusMenu(m.getIdSnack()), this::loadMenu);
        });
        acts.add(del); acts.add(edit); acts.add(add);
        p.add(acts, BorderLayout.SOUTH);
        return p;
    }

    private MenuSnack selectedMenu() {
        int r = menuTable.getSelectedRow();
        if (r < 0) { UiUtil.error(this, "Pilih menu terlebih dahulu."); return null; }
        int id = (int) menuModel.getValueAt(menuTable.convertRowIndexToModel(r), 0);
        return menuData.stream().filter(x -> x.getIdSnack() == id).findFirst().orElse(null);
    }

    private void formMenu(MenuSnack existing) {
        JTextField nama = new JTextField(existing == null ? "" : existing.getNamaSnack());
        JTextField harga = new JTextField(existing == null ? "" : existing.getHarga().toPlainString());
        JTextField stok = new JTextField(existing == null ? "50" : String.valueOf(existing.getStok()));
        JPanel form = new JPanel(new GridLayout(0, 1, 4, 4));
        form.add(new JLabel("Nama Snack")); form.add(nama);
        form.add(new JLabel("Harga")); form.add(harga);
        form.add(new JLabel("Stok")); form.add(stok);
        if (JOptionPane.showConfirmDialog(this, form, existing == null ? "Tambah Menu" : "Ubah Menu", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            BigDecimal h = new BigDecimal(harga.getText().trim());
            int s = Integer.parseInt(stok.getText().trim());
            if (existing == null) UiUtil.runAsync(this, () -> svc.tambahMenu(nama.getText(), h, s), id -> loadMenu());
            else UiUtil.runAsync(this, () -> svc.ubahMenu(existing.getIdSnack(), nama.getText(), h, s), this::loadMenu);
        }
    }

    private void loadAntrian() {
        UiUtil.runAsync(this, svc::daftarAntrianSnack, list -> {
            antrianModel.setRowCount(0);
            for (PesananSnack s : list)
                antrianModel.addRow(new Object[]{s.getIdPesananSnack(), "#" + s.getIdPemesanan(), s.getMenu().getNamaSnack(),
                        s.getJumlah(), Format.rupiah(s.getSubtotal()), s.getStatus()});
        });
    }

    private void loadMenu() {
        UiUtil.runAsync(this, svc::daftarMenu, list -> {
            menuData = list;
            menuModel.setRowCount(0);
            for (MenuSnack m : list)
                menuModel.addRow(new Object[]{m.getIdSnack(), m.getNamaSnack(), Format.rupiah(m.getHarga()), m.getStok()});
        });
    }
}