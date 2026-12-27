package com.bioskop.ui.swing;

import com.bioskop.enums.StatusBayar;
import com.bioskop.model.*;
import com.bioskop.payment.BayarNonTunai;
import com.bioskop.service.KatalogService;
import com.bioskop.service.PelangganService;
import com.bioskop.util.Format;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

public class PelangganFrame extends BaseDashboardFrame {
    private final PelangganService svc;
    private final KatalogService katalog = new KatalogService();

    private final JComboBox<Daerah> daerahBox = new JComboBox<>();
    private final JComboBox<CabangBioskop> cabangBox = new JComboBox<>();
    private final JPanel filmGrid = new JPanel(new GridLayout(0, 3, 14, 14));
    private final JPanel snackGrid = new JPanel(new GridLayout(0, 3, 14, 14));
    private final DefaultTableModel riwayatModel = UiUtil.readOnlyModel("ID", "Waktu", "Film", "Kursi", "Total", "Status", "Metode");
    private final JTable riwayatTable = UiUtil.createTable(riwayatModel);
    private List<Pemesanan> riwayatData = List.of();

    public PelangganFrame(Pelanggan user) {
        super(user, "Pelanggan");
        this.svc = new PelangganService(user);
        addPage("film", "Pesan Tiket", buildFilmPage(), this::loadDaerah);
        addPage("snack", "Menu Snack", buildSnackPage(), this::loadSnack);
        addPage("riwayat", "Riwayat Pesanan", buildRiwayatPage(), this::loadRiwayat);
        addPage("profil", "Profil Saya", buildProfilPage(user), null);
        showPage("film");
    }

    private JComponent buildFilmPage() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setOpaque(false);
        JPanel top = new JPanel(new BorderLayout(12, 0));
        top.setOpaque(false);
        top.add(UiUtil.sectionTitle("Sedang Tayang"), BorderLayout.WEST);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setOpaque(false);
        daerahBox.setRenderer(named(d -> d instanceof Daerah x ? x.getNamaDaerah() : String.valueOf(d)));
        cabangBox.setRenderer(named(c -> c instanceof CabangBioskop x ? x.getNamaCabang() : String.valueOf(c)));
        daerahBox.addActionListener(e -> loadCabang());
        cabangBox.addActionListener(e -> loadFilms());
        filters.add(new JLabel("Daerah:")); filters.add(daerahBox);
        filters.add(new JLabel("Cabang:")); filters.add(cabangBox);
        top.add(filters, BorderLayout.EAST);

        filmGrid.setOpaque(false);
        JScrollPane sp = new JScrollPane(filmGrid);
        sp.setBorder(null);
        sp.getViewport().setBackground(Theme.bg());

        p.add(top, BorderLayout.NORTH);
        p.add(sp, BorderLayout.CENTER);
        return p;
    }

    private JComponent buildSnackPage() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setOpaque(false);
        p.add(UiUtil.sectionTitle("Menu Snack"), BorderLayout.NORTH);
        snackGrid.setOpaque(false);
        JScrollPane sp = new JScrollPane(snackGrid);
        sp.setBorder(null);
        sp.getViewport().setBackground(Theme.bg());
        p.add(sp, BorderLayout.CENTER);
        return p;
    }

    private JComponent buildRiwayatPage() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setOpaque(false);
        p.add(UiUtil.sectionTitle("Riwayat Pesanan"), BorderLayout.NORTH);
        p.add(new JScrollPane(riwayatTable), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton addSnack = Theme.ghostButton("Tambah Snack");
        addSnack.addActionListener(e -> tambahSnackKeSelected());
        JButton bayar = Theme.primaryButton("Bayar Non-Tunai");
        bayar.addActionListener(e -> bayarSelected());
        JButton cetak = Theme.goldButton("Cetak E-Tiket");
        cetak.addActionListener(e -> cetakSelected());
        JButton batal = Theme.ghostButton("Batalkan");
        batal.addActionListener(e -> batalSelected());
        actions.add(addSnack); actions.add(batal); actions.add(bayar); actions.add(cetak);
        p.add(actions, BorderLayout.SOUTH);
        return p;
    }

    private void loadDaerah() {
        UiUtil.runAsync(this, katalog::getDaftarDaerah, list -> {
            daerahBox.removeAllItems();
            list.forEach(daerahBox::addItem);
            if (!list.isEmpty()) loadCabang();
        });
    }

    private void loadCabang() {
        Daerah d = (Daerah) daerahBox.getSelectedItem();
        if (d == null) return;
        UiUtil.runAsync(this, () -> katalog.getCabangByDaerah(d.getIdDaerah()), list -> {
            cabangBox.removeAllItems();
            list.forEach(cabangBox::addItem);
            if (!list.isEmpty()) loadFilms();
        });
    }

    private void loadFilms() {
        CabangBioskop c = (CabangBioskop) cabangBox.getSelectedItem();
        if (c == null) return;
        UiUtil.runAsync(this, () -> katalog.getFilmTayang(c.getIdCabang()), list -> {
            filmGrid.removeAll();
            for (Film f : list) {
                JPanel card = UiUtil.card(new BorderLayout(0, 10));
                JLabel badge = new JLabel(f.getGenre());
                badge.setFont(Theme.bodyBold(11));
                badge.setForeground(Theme.GOLD);
                JLabel title = new JLabel("<html>" + f.getJudul() + "</html>");
                title.setFont(Theme.heading(16));
                JLabel dur = new JLabel(f.getDurasiMenit() + " menit");
                dur.setForeground(Theme.muted());
                JPanel info = new JPanel(new GridLayout(0, 1, 0, 4));
                info.setOpaque(false);
                info.add(badge); info.add(title); info.add(dur);
                JButton btn = Theme.primaryButton("Pilih Jadwal");
                btn.addActionListener(e -> openBookingDialog(f, c));
                card.add(info, BorderLayout.CENTER);
                card.add(btn, BorderLayout.SOUTH);
                filmGrid.add(card);
            }
            filmGrid.revalidate();
            filmGrid.repaint();
        });
    }

    private void openBookingDialog(Film film, CabangBioskop cabang) {
        UiUtil.runAsync(this, () -> katalog.getJadwal(film.getIdFilm(), cabang.getIdCabang()), jadwals -> {
            if (jadwals.isEmpty()) { UiUtil.info(this, "Belum ada jadwal mendatang."); return; }
            JDialog dlg = new JDialog(this, "Pesan Tiket - " + film.getJudul(), true);
            dlg.setSize(760, 560);
            dlg.setLocationRelativeTo(this);
            JPanel body = new JPanel(new BorderLayout(0, 12));
            body.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

            JComboBox<JadwalTayang> jBox = new JComboBox<>(jadwals.toArray(new JadwalTayang[0]));
            jBox.setRenderer(named(o -> o instanceof JadwalTayang j ? Format.tanggalPendek(j.getTanggal()) + " " + Format.jam(j.getJamMulai()) + " | " + j.getStudio().getNamaStudio() + " | " + Format.rupiah(j.getHargaTiket()) : String.valueOf(o)));
            JLabel summary = new JLabel("Pilih kursi di bawah");
            summary.setFont(Theme.bodyBold(13));
            SeatGridPanel seats = new SeatGridPanel(null);
            SeatGridPanel[] ref = { seats };
            Runnable updateSum = () -> {
                JadwalTayang j = (JadwalTayang) jBox.getSelectedItem();
                int n = ref[0].getSelectedIds().size();
                if (j != null) summary.setText(n + " kursi dipilih | Total: " + Format.rupiah(j.getHargaTiket().multiply(BigDecimal.valueOf(n))));
            };
            ref[0] = new SeatGridPanel(updateSum);
            jBox.addActionListener(e -> {
                JadwalTayang j = (JadwalTayang) jBox.getSelectedItem();
                if (j != null) UiUtil.runAsync(dlg, () -> List.of(katalog.getSemuaKursi(j.getIdJadwal()), katalog.getKursiTersedia(j.getIdJadwal())),
                        res -> ref[0].load(res.get(0), res.get(1)));
            });
            JButton pesan = Theme.goldButton("Konfirmasi Pesan Tiket");
            pesan.addActionListener(e -> {
                JadwalTayang j = (JadwalTayang) jBox.getSelectedItem();
                List<Integer> picked = ref[0].getSelectedIds();
                if (j == null || picked.isEmpty()) { UiUtil.error(dlg, "Pilih minimal satu kursi."); return; }
                UiUtil.runAsync(dlg, () -> svc.pesanTiket(j.getIdJadwal(), picked), ps -> {
                    dlg.dispose();
                    UiUtil.info(this, "Pemesanan #" + ps.getIdPemesanan() + " dibuat (PENDING). Tambah snack dulu bila mau, lalu bayar di menu Riwayat.");
                    showPage("riwayat");
                });
            });
            JPanel foot = new JPanel(new BorderLayout());
            foot.add(summary, BorderLayout.WEST);
            foot.add(pesan, BorderLayout.EAST);
            body.add(jBox, BorderLayout.NORTH);
            body.add(ref[0], BorderLayout.CENTER);
            body.add(foot, BorderLayout.SOUTH);
            dlg.setContentPane(body);
            jBox.setSelectedIndex(0);
            dlg.setVisible(true);
        });
    }

    private void loadSnack() {
        UiUtil.runAsync(this, katalog::getMenuSnack, list -> {
            snackGrid.removeAll();
            for (MenuSnack m : list) {
                JPanel card = UiUtil.card(new GridLayout(0, 1, 0, 6));
                JLabel name = new JLabel(m.getNamaSnack());
                name.setFont(Theme.heading(15));
                JLabel price = new JLabel(Format.rupiah(m.getHarga()));
                price.setFont(Theme.bodyBold(14));
                price.setForeground(Theme.GOLD);
                JLabel stok = new JLabel("Stok: " + m.getStok());
                stok.setForeground(Theme.muted());
                card.add(name); card.add(price); card.add(stok);
                snackGrid.add(card);
            }
            snackGrid.revalidate();
            snackGrid.repaint();
        });
    }

    private void loadRiwayat() {
        UiUtil.runAsync(this, svc::lihatRiwayatPesanan, list -> {
            riwayatData = list;
            riwayatModel.setRowCount(0);
            for (Pemesanan p : list) {
                String film = p.getTiket().isEmpty() ? "-" : p.getTiket().get(0).getFilm().getJudul();
                String kursi = p.getTiket().stream().map(t -> t.getKursi().getKode()).collect(Collectors.joining(", "));
                riwayatModel.addRow(new Object[]{p.getIdPemesanan(), Format.waktu(p.getTanggalPesan()), film, kursi,
                        Format.rupiah(p.getTotalBayar()), p.getStatusBayar(), p.getMetodePembayaran() == null ? "Belum" : p.getMetodePembayaran().getNama()});
            }
        });
    }

    private Pemesanan selectedOrder() {
        int r = riwayatTable.getSelectedRow();
        if (r < 0) { UiUtil.error(this, "Pilih salah satu pesanan terlebih dahulu."); return null; }
        int id = (int) riwayatModel.getValueAt(riwayatTable.convertRowIndexToModel(r), 0);
        return riwayatData.stream().filter(x -> x.getIdPemesanan() == id).findFirst().orElse(null);
    }

    private void tambahSnackKeSelected() {
        Pemesanan p = selectedOrder();
        if (p == null) return;
        UiUtil.runAsync(this, katalog::getMenuSnack, menus -> {
            JComboBox<MenuSnack> box = new JComboBox<>(menus.toArray(new MenuSnack[0]));
            box.setRenderer(named(o -> o instanceof MenuSnack m ? m.getNamaSnack() + " - " + Format.rupiah(m.getHarga()) + " (stok " + m.getStok() + ")" : String.valueOf(o)));
            JSpinner qty = new JSpinner(new SpinnerNumberModel(1, 1, 20, 1));
            JPanel form = new JPanel(new GridLayout(0, 1, 4, 4));
            form.add(new JLabel("Menu Snack")); form.add(box);
            form.add(new JLabel("Jumlah")); form.add(qty);
            if (JOptionPane.showConfirmDialog(this, form, "Tambah Snack ke #" + p.getIdPemesanan(), JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                MenuSnack m = (MenuSnack) box.getSelectedItem();
                if (m != null) UiUtil.runAsync(this, () -> svc.beliSnack(p.getIdPemesanan(), m.getIdSnack(), (int) qty.getValue()), s -> {
                    UiUtil.info(this, "Ditambahkan: " + s.getMenu().getNamaSnack() + " x" + s.getJumlah());
                    loadRiwayat();
                });
            }
        });
    }

    private void bayarSelected() {
        Pemesanan p = selectedOrder();
        if (p == null) return;
        if (UiUtil.confirm(this, "Bayar non-tunai pesanan #" + p.getIdPemesanan() + " sebesar " + Format.rupiah(p.getTotalBayar()) + "?")) {
            UiUtil.runAsync(this, () -> svc.bayarTiket(p.getIdPemesanan(), new BayarNonTunai()), x -> {
                UiUtil.info(this, "Pembayaran berhasil. Tiket sudah bisa dicetak.");
                loadRiwayat();
            });
        }
    }

    private void cetakSelected() {
        Pemesanan p = selectedOrder();
        if (p == null) return;
        if (p.getStatusBayar() != StatusBayar.LUNAS) { UiUtil.error(this, "E-tiket hanya tersedia untuk pesanan LUNAS."); return; }
        UiUtil.runAsync(this, () -> svc.cetakETiket(p.getIdPemesanan()), list ->
                UiUtil.showTicketDialog(this, "E-Tiket #" + p.getIdPemesanan(), String.join("\n", list)));
    }

    private void batalSelected() {
        Pemesanan p = selectedOrder();
        if (p == null) return;
        if (UiUtil.confirm(this, "Batalkan pesanan #" + p.getIdPemesanan() + "?")) {
            UiUtil.runAsync(this, () -> svc.batalkanPesanan(p.getIdPemesanan()), x -> {
                UiUtil.info(this, "Pesanan dibatalkan.");
                loadRiwayat();
            });
        }
    }

    private static ListCellRenderer<Object> named(java.util.function.Function<Object, String> fn) {
        return new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                return super.getListCellRendererComponent(l, v == null ? "" : fn.apply(v), i, s, f);
            }
        };
    }

    private JComponent buildProfilPage(com.bioskop.model.Pelanggan u) {
        JTextField n = new JTextField(u.getNama(), 24), e = new JTextField(u.getEmail()), hp = new JTextField(u.getNoHp());
        JPasswordField pw = new JPasswordField();
        JButton simpan = Theme.primaryButton("Simpan");
        simpan.addActionListener(a -> UiUtil.runAsync(this, () -> new com.bioskop.service.AkunService().simpan(
                com.bioskop.enums.Role.PELANGGAN, u.getIdPelanggan(), n.getText(), e.getText(), new String(pw.getPassword()), hp.getText(), 0),
                () -> {
                    u.setNama(n.getText().trim()); u.setEmail(e.getText().trim()); u.setNoHp(hp.getText().trim()); pw.setText("");
                    UiUtil.info(this, "Profil disimpan.");
                }));
        JPanel f = new JPanel(new java.awt.GridLayout(0, 1, 4, 6));
        for (JComponent c : new JComponent[]{new JLabel("Nama"), n, new JLabel("Email"), e, new JLabel("No HP"), hp,
                new JLabel("Password baru (kosong = tetap)"), pw, simpan}) f.add(c);
        JPanel luar = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT));
        luar.add(f);
        return luar;
    }
}
