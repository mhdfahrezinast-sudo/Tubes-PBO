package com.bioskop.ui.swing;

import com.bioskop.model.*;
import com.bioskop.service.AdministratorService;
import com.bioskop.util.Format;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public class AdminFrame extends BaseDashboardFrame {
    private final AdministratorService svc;
    private final JComboBox<Object> lapCabang = new JComboBox<>(new Object[]{"Semua Cabang"});
    private final JPanel kpiRow = new JPanel(new GridLayout(1, 4, 12, 0));
    private final DefaultTableModel lapModel = UiUtil.readOnlyModel("Tanggal", "Pemesanan", "Tiket", "Tiket (Rp)", "Snack (Rp)", "Total (Rp)");
    private final DefaultTableModel filmModel = UiUtil.readOnlyModel("ID", "Judul", "Genre", "Durasi (menit)");
    private final JTable filmTable = UiUtil.createTable(filmModel);
    private final DefaultTableModel daerahModel = UiUtil.readOnlyModel("ID", "Nama Daerah");
    private final JTable daerahTable = UiUtil.createTable(daerahModel);
    private final DefaultTableModel cabangModel = UiUtil.readOnlyModel("ID", "Nama Cabang", "Alamat");
    private final JTable cabangTable = UiUtil.createTable(cabangModel);
    private final DefaultTableModel jadwalModel = UiUtil.readOnlyModel("ID", "Cabang", "Studio", "Film", "Tanggal", "Jam", "Harga");
    private final JTable jadwalTable = UiUtil.createTable(jadwalModel);

    public AdminFrame(Administrator user) {
        super(user, "Administrator");
        this.svc = new AdministratorService(user);
        addPage("laporan", "Laporan Penjualan", buildLaporanPage(), this::loadDefaultLaporan);
        addPage("film", "Data Film", buildFilmPage(), this::loadFilm);
        addPage("lokasi", "Daerah & Cabang", buildLokasiPage(), this::loadLokasi);
        addPage("jadwal", "Jadwal & Harga", buildJadwalPage(), this::loadJadwal);
        StudioPanel studioPanel = new StudioPanel(svc);
        AkunPanel akun = new AkunPanel();
        TransaksiPanel transaksi = new TransaksiPanel();
        addPage("studio", "Studio & Kursi", studioPanel, studioPanel::muat);
        addPage("akun", "Kelola Akun", akun, akun::muat);
        addPage("transaksi", "Transaksi", transaksi, transaksi::muat);
        showPage("laporan");
    }

    private JComponent buildLaporanPage() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setOpaque(false);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UiUtil.sectionTitle("Laporan Penjualan"), BorderLayout.WEST);

        JTextField dari = new JTextField(LocalDate.now().minusDays(30).toString(), 10);
        JTextField sampai = new JTextField(LocalDate.now().toString(), 10);
        JButton muat = Theme.primaryButton("Tampilkan");
        muat.addActionListener(e -> {
            try {
                loadLaporan(LocalDate.parse(dari.getText().trim()), LocalDate.parse(sampai.getText().trim()));
            } catch (java.time.format.DateTimeParseException ex) {
                UiUtil.error(this, "Format tanggal harus yyyy-MM-dd, misalnya 2026-12-27.");
            }
        });
        JPanel filt = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filt.setOpaque(false);
        filt.add(new JLabel("Cabang:")); filt.add(lapCabang);
        filt.add(new JLabel("Dari:")); filt.add(dari);
        filt.add(new JLabel("Sampai:")); filt.add(sampai);
        filt.add(muat);
        top.add(filt, BorderLayout.EAST);

        kpiRow.setOpaque(false);
        JPanel mid = new JPanel(new BorderLayout(0, 14));
        mid.setOpaque(false);
        mid.add(kpiRow, BorderLayout.NORTH);
        mid.add(new JScrollPane(UiUtil.createTable(lapModel)), BorderLayout.CENTER);

        p.add(top, BorderLayout.NORTH);
        p.add(mid, BorderLayout.CENTER);
        return p;
    }

    private void loadDefaultLaporan() {
        UiUtil.runAsync(this, svc::daftarCabang, list -> {
            lapCabang.removeAllItems();
            lapCabang.addItem("Semua Cabang");
            list.forEach(lapCabang::addItem);
        });
        loadLaporan(LocalDate.now().minusDays(30), LocalDate.now());
    }

    private void loadLaporan(LocalDate dari, LocalDate sampai) {
        int idCabang = lapCabang.getSelectedItem() instanceof CabangBioskop c ? c.getIdCabang() : 0;
        UiUtil.runAsync(this, () -> svc.lihatLaporanPenjualan(dari, sampai, idCabang), l -> {
            kpiRow.removeAll();
            kpiRow.add(UiUtil.kpiCard("Total Pemesanan", String.valueOf(l.getTotalPemesanan()), Theme.TEAL));
            kpiRow.add(UiUtil.kpiCard("Tiket Terjual", String.valueOf(l.getTotalTiket()), Theme.GOLD));
            kpiRow.add(UiUtil.kpiCard("Pendapatan Tiket", Format.rupiah(l.getTotalPendapatanTiket()), Theme.TEAL));
            kpiRow.add(UiUtil.kpiCard("Total Pendapatan", Format.rupiah(l.getTotalPendapatan()), Theme.GOLD));
            kpiRow.revalidate();
            kpiRow.repaint();

            lapModel.setRowCount(0);
            for (LaporanHarian h : l.getHarian())
                lapModel.addRow(new Object[]{Format.tanggalPendek(h.getTanggal()), h.getJumlahPemesanan(), h.getJumlahTiket(),
                        Format.rupiah(h.getPendapatanTiket()), Format.rupiah(h.getPendapatanSnack()), Format.rupiah(h.getTotal())});
        });
    }

    private JComponent buildFilmPage() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setOpaque(false);
        p.add(UiUtil.sectionTitle("Kelola Data Film"), BorderLayout.NORTH);
        p.add(new JScrollPane(filmTable), BorderLayout.CENTER);
        JPanel acts = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acts.setOpaque(false);
        JButton add = Theme.primaryButton("Tambah Film");
        add.addActionListener(e -> {
            JTextField j = new JTextField(), g = new JTextField(), d = new JTextField("120");
            JPanel f = new JPanel(new GridLayout(0, 1, 4, 4));
            f.add(new JLabel("Judul")); f.add(j); f.add(new JLabel("Genre")); f.add(g); f.add(new JLabel("Durasi (menit)")); f.add(d);
            if (JOptionPane.showConfirmDialog(this, f, "Tambah Film", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION)
                UiUtil.runAsync(this, () -> svc.tambahFilm(j.getText(), g.getText(), Integer.parseInt(d.getText().trim())), id -> loadFilm());
        });
        JButton del = Theme.ghostButton("Hapus");
        del.addActionListener(e -> {
            int r = filmTable.getSelectedRow();
            if (r < 0) return;
            int id = (int) filmModel.getValueAt(filmTable.convertRowIndexToModel(r), 0);
            if (UiUtil.confirm(this, "Hapus film #" + id + "?"))
                UiUtil.runAsync(this, () -> svc.hapusFilm(id), this::loadFilm);
        });
        JButton edit = Theme.goldButton("Ubah");
        edit.addActionListener(e -> {
            int r = filmTable.getSelectedRow();
            if (r < 0) { UiUtil.error(this, "Pilih film dulu."); return; }
            int m = filmTable.convertRowIndexToModel(r);
            JTextField j = new JTextField(String.valueOf(filmModel.getValueAt(m, 1)));
            JTextField g = new JTextField(String.valueOf(filmModel.getValueAt(m, 2)));
            JTextField d = new JTextField(String.valueOf(filmModel.getValueAt(m, 3)));
            if (form("Ubah Film", "Judul", j, "Genre", g, "Durasi (menit)", d))
                UiUtil.runAsync(this, () -> svc.ubahFilm((int) filmModel.getValueAt(m, 0), j.getText(), g.getText(),
                        Integer.parseInt(d.getText().trim())), this::loadFilm);
        });
        acts.add(del); acts.add(edit); acts.add(add);
        p.add(acts, BorderLayout.SOUTH);
        return p;
    }

    private JComponent buildLokasiPage() {
        JTabbedPane tabs = new JTabbedPane();
        JPanel dPanel = new JPanel(new BorderLayout(0, 8));
        dPanel.add(new JScrollPane(daerahTable), BorderLayout.CENTER);
        JButton addD = Theme.primaryButton("Tambah Daerah");
        addD.addActionListener(e -> {
            String nama = JOptionPane.showInputDialog(this, "Nama Daerah:");
            if (nama != null && !nama.isBlank()) UiUtil.runAsync(this, () -> svc.tambahDaerah(nama), id -> loadLokasi());
        });
        JButton editD = Theme.goldButton("Ubah");
        editD.addActionListener(e -> {
            Integer id = terpilih(daerahTable);
            if (id == null) return;
            String nama = JOptionPane.showInputDialog(this, "Nama baru:");
            if (nama != null && !nama.isBlank()) UiUtil.runAsync(this, () -> svc.ubahDaerah(id, nama), this::loadLokasi);
        });
        JButton delD = Theme.ghostButton("Hapus");
        delD.addActionListener(e -> {
            Integer id = terpilih(daerahTable);
            if (id != null && UiUtil.confirm(this, "Hapus daerah #" + id + "?"))
                UiUtil.runAsync(this, () -> svc.hapusDaerah(id), this::loadLokasi);
        });
        dPanel.add(baris(delD, editD, addD), BorderLayout.SOUTH);

        JPanel cPanel = new JPanel(new BorderLayout(0, 8));
        cPanel.add(new JScrollPane(cabangTable), BorderLayout.CENTER);
        JButton addC = Theme.primaryButton("Tambah Cabang");
        addC.addActionListener(e -> UiUtil.runAsync(this, svc::daftarDaerah, ds -> {
            JComboBox<Daerah> db = new JComboBox<>(ds.toArray(new Daerah[0]));
            JTextField n = new JTextField(), a = new JTextField();
            JPanel f = new JPanel(new GridLayout(0, 1, 4, 4));
            f.add(new JLabel("Daerah")); f.add(db); f.add(new JLabel("Nama Cabang")); f.add(n); f.add(new JLabel("Alamat")); f.add(a);
            if (JOptionPane.showConfirmDialog(this, f, "Tambah Cabang", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                Daerah sel = (Daerah) db.getSelectedItem();
                if (sel != null) UiUtil.runAsync(this, () -> svc.tambahCabang(sel.getIdDaerah(), n.getText(), a.getText()), id -> loadLokasi());
            }
        }));
        JButton editC = Theme.goldButton("Ubah");
        editC.addActionListener(e -> {
            Integer id = terpilih(cabangTable);
            if (id == null) return;
            UiUtil.runAsync(this, () -> java.util.Map.entry(svc.daftarDaerah(), svc.daftarCabang()), r -> {
                CabangBioskop lama = r.getValue().stream().filter(c -> c.getIdCabang() == id).findFirst().orElse(null);
                if (lama == null) return;
                JComboBox<Daerah> db = new JComboBox<>(r.getKey().toArray(new Daerah[0]));
                r.getKey().stream().filter(d -> d.getIdDaerah() == lama.getIdDaerah()).forEach(db::setSelectedItem);
                JTextField n = new JTextField(lama.getNamaCabang()), a = new JTextField(lama.getAlamat());
                if (form("Ubah Cabang", "Daerah", db, "Nama Cabang", n, "Alamat", a))
                    UiUtil.runAsync(this, () -> svc.ubahCabang(id, ((Daerah) db.getSelectedItem()).getIdDaerah(),
                            n.getText(), a.getText()), this::loadLokasi);
            });
        });
        JButton delC = Theme.ghostButton("Hapus");
        delC.addActionListener(e -> {
            Integer id = terpilih(cabangTable);
            if (id != null && UiUtil.confirm(this, "Hapus cabang #" + id + "?"))
                UiUtil.runAsync(this, () -> svc.hapusCabang(id), this::loadLokasi);
        });
        JButton studio = Theme.ghostButton("Tambah Studio");
        studio.addActionListener(e -> {
            Integer id = terpilih(cabangTable);
            if (id == null) return;
            JTextField n = new JTextField("Studio 1"), b = new JTextField("5"), k = new JTextField("8");
            if (form("Tambah Studio", "Nama Studio", n, "Jumlah Baris", b, "Kursi per Baris", k))
                UiUtil.runAsync(this, () -> svc.tambahStudio(id, n.getText(), Integer.parseInt(b.getText().trim()),
                        Integer.parseInt(k.getText().trim())), x -> UiUtil.info(this, "Studio ditambahkan."));
        });
        cPanel.add(baris(studio, delC, editC, addC), BorderLayout.SOUTH);

        tabs.addTab("Daerah", dPanel);
        tabs.addTab("Cabang Bioskop", cPanel);
        return tabs;
    }

    private JComponent buildJadwalPage() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setOpaque(false);
        p.add(UiUtil.sectionTitle("Jadwal Tayang & Harga Tiket"), BorderLayout.NORTH);
        p.add(new JScrollPane(jadwalTable), BorderLayout.CENTER);
        JPanel acts = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acts.setOpaque(false);
        JButton add = Theme.primaryButton("Tambah Jadwal");
        add.addActionListener(e -> UiUtil.runAsync(this, () -> {
            java.util.List<Film> films = svc.daftarFilm();
            java.util.Map<String, Integer> studios = new java.util.LinkedHashMap<>();
            for (CabangBioskop c : svc.daftarCabang())
                for (var st : svc.daftarStudio(c.getIdCabang()))
                    studios.put(c.getNamaCabang() + " - " + st.getNamaStudio(), st.getIdStudio());
            return java.util.Map.entry(films, studios);
        }, r -> {
            JComboBox<Film> fb = new JComboBox<>(r.getKey().toArray(new Film[0]));
            JComboBox<String> sb = new JComboBox<>(r.getValue().keySet().toArray(new String[0]));
            JTextField tgl = new JTextField(LocalDate.now().plusDays(1).toString());
            JTextField jam = new JTextField("19:00"), hrg = new JTextField("50000");
            if (form("Tambah Jadwal", "Film", fb, "Studio", sb, "Tanggal (yyyy-MM-dd)", tgl, "Jam (HH:mm)", jam, "Harga", hrg))
                UiUtil.runAsync(this, () -> svc.tambahJadwal(((Film) fb.getSelectedItem()).getIdFilm(), r.getValue().get((String) sb.getSelectedItem()),
                        LocalDate.parse(tgl.getText().trim()), LocalTime.parse(jam.getText().trim()), new BigDecimal(hrg.getText().trim())), id -> loadJadwal());
        }));
        JButton price = Theme.goldButton("Ubah Harga");
        price.addActionListener(e -> {
            int r = jadwalTable.getSelectedRow();
            if (r < 0) return;
            int id = (int) jadwalModel.getValueAt(jadwalTable.convertRowIndexToModel(r), 0);
            String val = JOptionPane.showInputDialog(this, "Harga baru untuk jadwal #" + id + ":");
            if (val != null && !val.isBlank()) UiUtil.runAsync(this, () -> svc.ubahHargaTiket(id, new BigDecimal(val.trim())), this::loadJadwal);
        });
        JButton ubah = Bagian.tombol("Ubah", () -> {
            Integer id = Bagian.terpilih(this, jadwalTable);
            if (id == null) return;
            UiUtil.runAsync(this, () -> svc.daftarJadwal().stream().filter(x -> x.getIdJadwal() == id).findFirst().orElseThrow(), j -> {
                JTextField tgl = new JTextField(j.getTanggal().toString()), jam = new JTextField(j.getJamMulai().toString());
                if (Bagian.form(this, "Ubah Jadwal", "Tanggal (yyyy-MM-dd)", tgl, "Jam (HH:mm)", jam))
                    UiUtil.runAsync(this, () -> svc.ubahJadwal(id, j.getFilm().getIdFilm(), j.getStudio().getIdStudio(),
                            LocalDate.parse(tgl.getText().trim()), LocalTime.parse(jam.getText().trim())), this::loadJadwal);
            });
        });
        JButton hapus = Bagian.tombol("Hapus", () -> {
            Integer id = Bagian.terpilih(this, jadwalTable);
            if (id != null && UiUtil.confirm(this, "Hapus jadwal #" + id + "?"))
                UiUtil.runAsync(this, () -> svc.hapusJadwal(id), this::loadJadwal);
        });
        acts.add(hapus); acts.add(ubah); acts.add(price); acts.add(add);
        p.add(acts, BorderLayout.SOUTH);
        return p;
    }

    /** Dialog isian: pasangan label, komponen. */
    private boolean form(String judul, Object... isi) {
        JPanel f = new JPanel(new GridLayout(0, 1, 4, 4));
        for (Object o : isi) f.add(o instanceof String ? new JLabel((String) o) : (JComponent) o);
        return JOptionPane.showConfirmDialog(this, f, judul, JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION;
    }

    private Integer terpilih(JTable t) {
        int r = t.getSelectedRow();
        if (r < 0) { UiUtil.error(this, "Pilih data di tabel dulu."); return null; }
        return (Integer) t.getValueAt(t.convertRowIndexToModel(r), 0);
    }

    private JPanel baris(JButton... tombol) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        for (JButton b : tombol) p.add(b);
        return p;
    }

    private void loadFilm() {
        UiUtil.runAsync(this, svc::daftarFilm, list -> {
            filmModel.setRowCount(0);
            for (Film f : list) filmModel.addRow(new Object[]{f.getIdFilm(), f.getJudul(), f.getGenre(), f.getDurasiMenit()});
        });
    }

    private void loadLokasi() {
        UiUtil.runAsync(this, svc::daftarDaerah, list -> {
            daerahModel.setRowCount(0);
            for (Daerah d : list) daerahModel.addRow(new Object[]{d.getIdDaerah(), d.getNamaDaerah()});
        });
        UiUtil.runAsync(this, svc::daftarCabang, list -> {
            cabangModel.setRowCount(0);
            for (CabangBioskop c : list) cabangModel.addRow(new Object[]{c.getIdCabang(), c.getNamaCabang(), c.getAlamat()});
        });
    }

    private void loadJadwal() {
        UiUtil.runAsync(this, svc::daftarJadwal, list -> {
            jadwalModel.setRowCount(0);
            for (JadwalTayang j : list)
                jadwalModel.addRow(new Object[]{j.getIdJadwal(), j.getStudio().getCabang().getNamaCabang(), j.getStudio().getNamaStudio(),
                        j.getFilm().getJudul(), Format.tanggalPendek(j.getTanggal()), Format.jam(j.getJamMulai()), Format.rupiah(j.getHargaTiket())});
        });
    }
}