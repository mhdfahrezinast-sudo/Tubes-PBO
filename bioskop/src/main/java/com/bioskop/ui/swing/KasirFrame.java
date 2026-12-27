package com.bioskop.ui.swing;

import com.bioskop.service.AdministratorService;
import com.bioskop.service.AkunService;
import com.bioskop.model.*;
import com.bioskop.service.KasirService;
import com.bioskop.service.KatalogService;
import com.bioskop.util.Format;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.stream.Collectors;

public class KasirFrame extends BaseDashboardFrame {
    private final KasirService svc;
    private final KatalogService katalog = new KatalogService();
    private final DefaultTableModel pendingModel = UiUtil.readOnlyModel("ID", "Waktu", "Pelanggan", "Film", "Kursi", "Total", "Metode");
    private final JTable pendingTable = UiUtil.createTable(pendingModel);
    private List<Pemesanan> pendingData = List.of();
    private final DefaultTableModel tiketCabangModel = UiUtil.readOnlyModel(
            "Kode Tiket", "#Pemesanan", "Film", "Tanggal", "Jam", "Kursi", "Status Cetak");
    private final JTable tiketCabangTable = UiUtil.createTable(tiketCabangModel);
    private List<Tiket> tiketCabangData = List.of();

    public KasirFrame(Kasir user) {
        super(user, "Kasir");
        this.svc = new KasirService(user);
        addPage("verifikasi", "Pesanan Belum Dibayar", buildVerifikasiPage(), this::loadPending);
        addPage("offline", "Pemesanan Offline", buildOfflinePage(), () -> reloadOffline.run());
        addPage("cetak", "Cetak Tiket Fisik", buildCetakPage(), this::loadTiketCabang);
        showPage("verifikasi");
    }

    private Runnable reloadOffline;

    private JComponent buildVerifikasiPage() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setOpaque(false);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UiUtil.sectionTitle("Pesanan Online Belum Dibayar"), BorderLayout.WEST);
        JButton refresh = Theme.ghostButton("Muat Ulang");
        refresh.addActionListener(e -> loadPending());
        top.add(refresh, BorderLayout.EAST);

        JPanel acts = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acts.setOpaque(false);
        JButton tolak = Theme.ghostButton("Batalkan");
        tolak.addActionListener(e -> batalkanSelected());
        acts.add(tolak);

        p.add(top, BorderLayout.NORTH);
        p.add(new JScrollPane(pendingTable), BorderLayout.CENTER);
        p.add(acts, BorderLayout.SOUTH);
        return p;
    }

    private JComponent buildOfflinePage() {
        JPanel p = UiUtil.card(new BorderLayout(0, 14));
        p.add(UiUtil.sectionTitle("Loket Pemesanan Offline (Walk-in)"), BorderLayout.NORTH);
        JTextField idPel = new JTextField();
        int idCabang = svc.getKasir().getIdCabang();
        JLabel cabang = new JLabel("-");
        JComboBox<Film> fBox = new JComboBox<>();
        JComboBox<JadwalTayang> jBox = new JComboBox<>();
        jBox.setRenderer(named(o -> o instanceof JadwalTayang j
                ? Format.tanggalPendek(j.getTanggal()) + " " + Format.jam(j.getJamMulai())
                  + " | " + j.getStudio().getNamaStudio() + " | " + Format.rupiah(j.getHargaTiket())
                : String.valueOf(o)));
        SeatGridPanel seats = new SeatGridPanel(null);

        reloadOffline = () -> UiUtil.runAsync(this, () -> {
            String nama = new AdministratorService(null).daftarCabang().stream()
                    .filter(c -> c.getIdCabang() == idCabang).map(CabangBioskop::getNamaCabang).findFirst().orElse("-");
            return java.util.Map.entry(nama, katalog.getFilmTayang(idCabang));
        }, r -> { cabang.setText(r.getKey()); fBox.removeAllItems(); r.getValue().forEach(fBox::addItem); });
        fBox.addActionListener(e -> {
            Film f = (Film) fBox.getSelectedItem();
            if (f != null) UiUtil.runAsync(this, () -> katalog.getJadwal(f.getIdFilm(), idCabang), l -> { jBox.removeAllItems(); l.forEach(jBox::addItem); });
        });
        jBox.addActionListener(e -> {
            JadwalTayang j = (JadwalTayang) jBox.getSelectedItem();
            if (j != null) UiUtil.runAsync(this, () -> List.of(katalog.getSemuaKursi(j.getIdJadwal()), katalog.getKursiTersedia(j.getIdJadwal())), r -> seats.load(r.get(0), r.get(1)));
        });

        java.util.Map<Integer, Integer> keranjang = new java.util.LinkedHashMap<>();
        JLabel isiKeranjang = new JLabel("-");
        JComboBox<MenuSnack> snack = new JComboBox<>();
        snack.setRenderer(named(o -> o instanceof MenuSnack m
                ? m.getNamaSnack() + " - " + Format.rupiah(m.getHarga()) + " (stok " + m.getStok() + ")"
                : String.valueOf(o)));
        JSpinner qty = new JSpinner(new SpinnerNumberModel(1, 1, 20, 1));
        JButton tambah = Theme.ghostButton("Tambah Snack");
        tambah.addActionListener(e -> {
            MenuSnack m = (MenuSnack) snack.getSelectedItem();
            if (m == null) return;
            keranjang.merge(m.getIdSnack(), (Integer) qty.getValue(), Integer::sum);
            isiKeranjang.setText((isiKeranjang.getText().equals("-") ? "" : isiKeranjang.getText() + ", ") + qty.getValue() + "x " + m.getNamaSnack());
        });
        JButton kosongkan = Theme.ghostButton("Kosongkan Snack");
        kosongkan.addActionListener(e -> { keranjang.clear(); isiKeranjang.setText("-"); });
        Runnable muatJadwal = reloadOffline;
        reloadOffline = () -> {
            muatJadwal.run();
            UiUtil.runAsync(this, katalog::getMenuSnack, l -> { snack.removeAllItems(); l.forEach(snack::addItem); });
        };

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 6));
        form.setOpaque(false);
        form.add(new JLabel("No HP Pelanggan (kosong = Walk-in)")); form.add(idPel);
        form.add(new JLabel("Cabang")); form.add(cabang);
        form.add(new JLabel("Film")); form.add(fBox);
        form.add(new JLabel("Jadwal")); form.add(jBox);

        form.add(new JLabel("Snack")); form.add(snack);
        form.add(qty); form.add(tambah);
        form.add(isiKeranjang); form.add(kosongkan);

        JButton submit = Theme.primaryButton("Buat Pesanan & Terima Tunai");
        submit.addActionListener(e -> {
            JadwalTayang j = (JadwalTayang) jBox.getSelectedItem();
            List<Integer> picked = seats.getSelectedIds();
            if (j == null || picked.isEmpty()) { UiUtil.error(this, "Pilih jadwal dan kursi."); return; }
            UiUtil.runAsync(this, () -> {
                Integer pelId = new AkunService().cariIdByNoHp(idPel.getText());
                Pemesanan ps = svc.layaniPemesananOffline(pelId, j.getIdJadwal(), picked);
                try {
                    keranjang.forEach((menu, n) -> svc.tambahSnack(ps.getIdPemesanan(), menu, n));
                } catch (RuntimeException ex) {
                    svc.batalkanPemesanan(ps.getIdPemesanan()); // mis. stok kurang: jangan tinggalkan pesanan setengah jadi
                    throw ex;
                }
                return svc.terimaPembayaranTunai(ps.getIdPemesanan());
            }, ps -> {
                UiUtil.info(this, "Pemesanan offline #" + ps.getIdPemesanan() + " LUNAS.");
                keranjang.clear(); isiKeranjang.setText("-"); idPel.setText("");
                loadPending();
                // muat ulang kursi supaya yang baru dibeli langsung merah, lalu tampilkan tiket
                UiUtil.runAsync(this, () -> List.of(katalog.getSemuaKursi(j.getIdJadwal()), katalog.getKursiTersedia(j.getIdJadwal())),
                        r -> seats.load(r.get(0), r.get(1)));
                UiUtil.runAsync(this, () -> svc.cetakTiketFisik(ps.getIdPemesanan()),
                        l -> UiUtil.showTicketDialog(this, judulTiket(l), String.join("\n", l)));
            });
        });

        JPanel mid = new JPanel(new BorderLayout(0, 10));
        mid.setOpaque(false);
        mid.add(form, BorderLayout.NORTH);
        mid.add(seats, BorderLayout.CENTER);
        p.add(mid, BorderLayout.CENTER);
        p.add(submit, BorderLayout.SOUTH);
        return p;
    }

    private JComponent buildCetakPage() {
        JPanel p = UiUtil.card(new BorderLayout(0, 14));

        JTextField byId = new JTextField(18);
        JTextField byKode = new JTextField(18);
        JButton b1 = Theme.primaryButton("Cetak by ID Pemesanan");
        JButton b2 = Theme.goldButton("Cetak by Kode Tiket");

        b1.addActionListener(e -> UiUtil.runAsync(this, () -> svc.cetakTiketFisik(parseId(byId.getText())),
                list -> UiUtil.showTicketDialog(this, judulTiket(list), String.join("\n", list))));
        b2.addActionListener(e -> UiUtil.runAsync(this, () -> svc.cetakTiketFisikByKode(byKode.getText()),
                teks -> UiUtil.showTicketDialog(this, judulTiket(List.of(teks)), teks)));

        // Bagian atas: cetak manual — Nomor Pemesanan di kiri, Kode Tiket di kanan (sejajar)
        JPanel form = UiUtil.card(new GridLayout(1, 2, 24, 0));
        form.add(kolomCetak("Nomor Pemesanan:", byId, b1));
        form.add(kolomCetak("Kode Tiket:", byKode, b2));
        JPanel atas = new JPanel(new BorderLayout(0, 12));
        atas.setOpaque(false);
        atas.add(UiUtil.sectionTitle("Cetak Tiket Fisik"), BorderLayout.NORTH);
        atas.add(form, BorderLayout.CENTER);
        p.add(atas, BorderLayout.NORTH);

        // Bagian bawah: daftar tiket LUNAS di cabang ini + cetak ulang
        JPanel daftar = new JPanel(new BorderLayout(0, 8));
        daftar.setOpaque(false);
        daftar.add(UiUtil.sectionTitle("Tiket LUNAS Cabang Ini"), BorderLayout.NORTH);
        daftar.add(new JScrollPane(tiketCabangTable), BorderLayout.CENTER);
        JPanel acts = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acts.setOpaque(false);
        JButton muatUlang = Theme.ghostButton("Muat Ulang");
        muatUlang.addActionListener(e -> loadTiketCabang());
        JButton cetakUlang = Theme.primaryButton("Cetak Ulang");
        cetakUlang.addActionListener(e -> cetakUlangSelected());
        acts.add(muatUlang);
        acts.add(cetakUlang);
        daftar.add(acts, BorderLayout.SOUTH);
        p.add(daftar, BorderLayout.CENTER);
        return p;
    }

    private static JPanel kolomCetak(String label, JTextField field, JButton button) {
        JPanel k = new JPanel();
        k.setOpaque(false);
        k.setLayout(new BoxLayout(k, BoxLayout.Y_AXIS));
        JLabel l = new JLabel(label);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, field.getPreferredSize().height));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        k.add(l);
        k.add(Box.createVerticalStrut(6));
        k.add(field);
        k.add(Box.createVerticalStrut(8));
        k.add(button);
        return k;
    }

    private void loadTiketCabang() {
        UiUtil.runAsync(this, svc::daftarTiketCabang, list -> {
            tiketCabangData = list;
            tiketCabangModel.setRowCount(0);
            for (Tiket t : list) {
                tiketCabangModel.addRow(new Object[]{
                        t.getKodeTiket(), t.getIdPemesanan(), t.getFilm().getJudul(),
                        Format.tanggalPendek(t.getJadwalTayang().getTanggal()),
                        Format.jam(t.getJadwalTayang().getJamMulai()),
                        t.getKursi().getKode(), t.getStatusCetak()});
            }
        });
    }

    private void cetakUlangSelected() {
        int r = tiketCabangTable.getSelectedRow();
        if (r < 0) { UiUtil.error(this, "Pilih tiket dulu."); return; }
        String kode = (String) tiketCabangModel.getValueAt(tiketCabangTable.convertRowIndexToModel(r), 0);
        UiUtil.runAsync(this, () -> svc.cetakTiketFisikByKode(kode),
                teks -> UiUtil.showTicketDialog(this, "Tiket Fisik - " + kode, teks));
    }

    private static String judulTiket(List<String> teks) {
        for (String baris : teks) {
            String b = baris.trim();
            if (b.startsWith("Kode Tiket")) {
                int i = b.indexOf(':');
                if (i >= 0) return "Tiket Fisik - " + b.substring(i + 1).trim();
            }
        }
        return "Tiket Fisik";
    }

    private static int parseId(String s) {
        try { return Integer.parseInt(s.trim()); }
        catch (NumberFormatException e) { throw new com.bioskop.util.AppException("Nomor pemesanan harus angka."); }
    }

    private static ListCellRenderer<Object> named(java.util.function.Function<Object, String> fn) {
        return new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                return super.getListCellRendererComponent(l, v == null ? "" : fn.apply(v), i, s, f);
            }
        };
    }

    private void loadPending() {
        UiUtil.runAsync(this, svc::daftarMenungguPembayaran, list -> {
            pendingData = list;
            pendingModel.setRowCount(0);
            for (Pemesanan p : list) {
                String film = p.getTiket().isEmpty() ? "-" : p.getTiket().get(0).getFilm().getJudul();
                String kursi = p.getTiket().stream().map(t -> t.getKursi().getKode()).collect(Collectors.joining(", "));
                pendingModel.addRow(new Object[]{p.getIdPemesanan(), Format.waktu(p.getTanggalPesan()), p.getNamaPelanggan(),
                        film, kursi, Format.rupiah(p.getTotalBayar()), p.getMetodePembayaran() == null ? "Belum" : p.getMetodePembayaran().getNama()});
            }
        });
    }

    private void batalkanSelected() {
        int r = pendingTable.getSelectedRow();
        if (r < 0) { UiUtil.error(this, "Pilih pesanan dulu."); return; }
        int id = (int) pendingModel.getValueAt(pendingTable.convertRowIndexToModel(r), 0);
        if (UiUtil.confirm(this, "Batalkan #" + id + "?")) UiUtil.runAsync(this, () -> svc.batalkanPemesanan(id), x -> { UiUtil.info(this, "#" + id + " dibatalkan."); loadPending(); });
    }
}