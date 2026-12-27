package com.bioskop.ui.swing;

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

    public KasirFrame(Kasir user) {
        super(user, "Kasir");
        this.svc = new KasirService(user);
        addPage("verifikasi", "Verifikasi Pembayaran", buildVerifikasiPage(), this::loadPending);
        addPage("offline", "Pemesanan Offline", buildOfflinePage(), null);
        addPage("cetak", "Cetak Tiket Fisik", buildCetakPage(), null);
        showPage("verifikasi");
    }

    private JComponent buildVerifikasiPage() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setOpaque(false);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UiUtil.sectionTitle("Antrian Menunggu Pembayaran"), BorderLayout.WEST);
        JButton refresh = Theme.ghostButton("Muat Ulang");
        refresh.addActionListener(e -> loadPending());
        top.add(refresh, BorderLayout.EAST);

        JPanel acts = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acts.setOpaque(false);
        JButton tunai = Theme.goldButton("Terima Tunai");
        tunai.addActionListener(e -> actionSelected(0));
        JButton terima = Theme.primaryButton("Terima Non-Tunai");
        terima.addActionListener(e -> actionSelected(1));
        JButton tolak = Theme.ghostButton("Tolak / Batalkan");
        tolak.addActionListener(e -> actionSelected(2));
        acts.add(tolak); acts.add(tunai); acts.add(terima);

        p.add(top, BorderLayout.NORTH);
        p.add(new JScrollPane(pendingTable), BorderLayout.CENTER);
        p.add(acts, BorderLayout.SOUTH);
        return p;
    }

    private JComponent buildOfflinePage() {
        JPanel p = UiUtil.card(new BorderLayout(0, 14));
        p.add(UiUtil.sectionTitle("Loket Pemesanan Offline (Walk-in)"), BorderLayout.NORTH);
        JTextField idPel = new JTextField();
        JComboBox<Daerah> dBox = new JComboBox<>();
        JComboBox<CabangBioskop> cBox = new JComboBox<>();
        JComboBox<Film> fBox = new JComboBox<>();
        JComboBox<JadwalTayang> jBox = new JComboBox<>();
        SeatGridPanel seats = new SeatGridPanel(null);

        dBox.addActionListener(e -> {
            Daerah d = (Daerah) dBox.getSelectedItem();
            if (d != null) UiUtil.runAsync(this, () -> katalog.getCabangByDaerah(d.getIdDaerah()), l -> { cBox.removeAllItems(); l.forEach(cBox::addItem); });
        });
        cBox.addActionListener(e -> {
            CabangBioskop c = (CabangBioskop) cBox.getSelectedItem();
            if (c != null) UiUtil.runAsync(this, () -> katalog.getFilmTayang(c.getIdCabang()), l -> { fBox.removeAllItems(); l.forEach(fBox::addItem); });
        });
        fBox.addActionListener(e -> {
            CabangBioskop c = (CabangBioskop) cBox.getSelectedItem();
            Film f = (Film) fBox.getSelectedItem();
            if (c != null && f != null) UiUtil.runAsync(this, () -> katalog.getJadwal(f.getIdFilm(), c.getIdCabang()), l -> { jBox.removeAllItems(); l.forEach(jBox::addItem); });
        });
        jBox.addActionListener(e -> {
            JadwalTayang j = (JadwalTayang) jBox.getSelectedItem();
            if (j != null) UiUtil.runAsync(this, () -> List.of(katalog.getSemuaKursi(j.getIdJadwal()), katalog.getKursiTersedia(j.getIdJadwal())), r -> seats.load(r.get(0), r.get(1)));
        });

        JButton init = Theme.ghostButton("Muat Daerah");
        init.addActionListener(e -> UiUtil.runAsync(this, katalog::getDaftarDaerah, l -> { dBox.removeAllItems(); l.forEach(dBox::addItem); }));

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 6));
        form.setOpaque(false);
        form.add(new JLabel("ID Pelanggan (kosong = Walk-in)")); form.add(idPel);
        form.add(new JLabel("Daerah")); form.add(dBox);
        form.add(new JLabel("Cabang")); form.add(cBox);
        form.add(new JLabel("Film")); form.add(fBox);
        form.add(new JLabel("Jadwal")); form.add(jBox);
        form.add(new JLabel("Data")); form.add(init);

        JButton submit = Theme.primaryButton("Buat Pesanan & Terima Tunai");
        submit.addActionListener(e -> {
            JadwalTayang j = (JadwalTayang) jBox.getSelectedItem();
            List<Integer> picked = seats.getSelectedIds();
            if (j == null || picked.isEmpty()) { UiUtil.error(this, "Pilih jadwal dan kursi."); return; }
            Integer pelId = idPel.getText().trim().isEmpty() ? null : Integer.parseInt(idPel.getText().trim());
            UiUtil.runAsync(this, () -> {
                Pemesanan ps = svc.layaniPemesananOffline(pelId, j.getIdJadwal(), picked);
                return svc.terimaPembayaranTunai(ps.getIdPemesanan());
            }, ps -> {
                UiUtil.info(this, "Pemesanan offline #" + ps.getIdPemesanan() + " LUNAS.");
                loadPending();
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
        JPanel p = UiUtil.card(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.gridx = 0;

        JTextField byId = new JTextField(18);
        JTextField byKode = new JTextField(18);
        JButton b1 = Theme.primaryButton("Cetak by ID Pemesanan");
        JButton b2 = Theme.goldButton("Cetak by Kode Tiket");

        b1.addActionListener(e -> UiUtil.runAsync(this, () -> svc.cetakTiketFisik(Integer.parseInt(byId.getText().trim())),
                list -> UiUtil.showTicketDialog(this, "Tiket Fisik", String.join("\n", list))));
        b2.addActionListener(e -> UiUtil.runAsync(this, () -> svc.cetakTiketFisikByKode(byKode.getText()),
                teks -> UiUtil.showTicketDialog(this, "Tiket Fisik", teks)));

        g.gridy = 0; p.add(UiUtil.sectionTitle("Cetak Tiket Fisik"), g);
        g.gridy = 1; p.add(new JLabel("Nomor Pemesanan:"), g);
        g.gridy = 2; p.add(byId, g);
        g.gridy = 3; p.add(b1, g);
        g.gridy = 4; p.add(new JLabel("Kode Tiket:"), g);
        g.gridy = 5; p.add(byKode, g);
        g.gridy = 6; p.add(b2, g);
        return p;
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

    private void actionSelected(int mode) {
        int r = pendingTable.getSelectedRow();
        if (r < 0) { UiUtil.error(this, "Pilih pesanan dulu."); return; }
        int id = (int) pendingModel.getValueAt(pendingTable.convertRowIndexToModel(r), 0);
        if (mode == 0) UiUtil.runAsync(this, () -> svc.terimaPembayaranTunai(id), x -> { UiUtil.info(this, "#" + id + " LUNAS (Tunai)."); loadPending(); });
        else if (mode == 1) UiUtil.runAsync(this, () -> svc.verifikasiPembayaran(id, true), x -> { UiUtil.info(this, "#" + id + " diverifikasi LUNAS."); loadPending(); });
        else if (UiUtil.confirm(this, "Tolak/batalkan #" + id + "?")) UiUtil.runAsync(this, () -> svc.batalkanPemesanan(id), x -> { UiUtil.info(this, "#" + id + " dibatalkan."); loadPending(); });
    }
}