package com.bioskop.ui;

import com.bioskop.model.DashboardAdmin;
import com.bioskop.model.*;
import com.bioskop.service.AdministratorService;
import com.bioskop.util.Format;

import java.time.LocalDate;

class AdminMenu implements DashboardAdmin {
    private final Input in;
    private final AdministratorService svc;
    private final Administrator user;

    AdminMenu(Input in, Administrator user) { this.in = in; this.user = user; this.svc = new AdministratorService(user); }

    public void tampilkan() {
        while (true) {
            System.out.println("\n===== DASHBOARD ADMINISTRATOR: " + user.getNama() + " =====");
            System.out.println("1. Kelola data daerah & cabang\n2. Kelola data film\n3. Kelola jadwal & studio\n"
                    + "4. Kelola harga tiket\n5. Laporan penjualan\n0. Logout");
            switch (in.text("Pilih")) {
                case "1": user.kelolaDaerahCabang(); break;
                case "2": user.kelolaFilm(); break;
                case "3": user.kelolaJadwalStudio(); break;
                case "4": user.kelolaHargaTiket(); break;
                case "5": in.aman(this::laporan); break;
                case "0": return;
                default: System.out.println("  ! Pilihan tidak valid.");
            }
        }
    }

    @Override public void daerahCabang() {
        String p = in.text("1. Daerah  2. Cabang  0. Kembali");
        if (p.equals("1")) daerah(); else if (p.equals("2")) cabang();
    }

    @Override public void jadwalStudio() {
        String p = in.text("1. Jadwal tayang  2. Studio & kursi  0. Kembali");
        if (p.equals("1")) jadwal(); else if (p.equals("2")) studio();
    }

    @Override public void hargaTiket() { in.aman(this::harga); }

    // ---------------------------------------------------------------- daerah
    private void daerah() {
        while (true) {
            System.out.println("\n-- Daerah --");
            svc.daftarDaerah().forEach(d -> System.out.printf("  #%d %s%n", d.getIdDaerah(), d.getNamaDaerah()));
            System.out.println("1. Tambah  2. Ubah  3. Hapus  0. Kembali");
            switch (in.text("Pilih")) {
                case "1": in.aman(() -> { svc.tambahDaerah(in.text("Nama daerah")); System.out.println("  Ditambahkan."); }); break;
                case "2": in.aman(() -> { Daerah d = pilihDaerah("Ubah daerah:"); if (d != null) { svc.ubahDaerah(d.getIdDaerah(), in.text("Nama baru")); System.out.println("  Diubah."); } }); break;
                case "3": in.aman(() -> { Daerah d = pilihDaerah("Hapus daerah:"); if (d != null && in.yesNo("Hapus " + d.getNamaDaerah() + "?")) { svc.hapusDaerah(d.getIdDaerah()); System.out.println("  Dihapus."); } }); break;
                case "0": return;
                default: System.out.println("  ! Pilihan tidak valid.");
            }
        }
    }

    // ---------------------------------------------------------------- cabang
    private void cabang() {
        while (true) {
            System.out.println("\n-- Cabang --");
            svc.daftarCabang().forEach(c -> System.out.printf("  #%d %s (%s)%n", c.getIdCabang(), c.getNamaCabang(), c.getAlamat()));
            System.out.println("1. Tambah  2. Ubah  3. Hapus  0. Kembali");
            switch (in.text("Pilih")) {
                case "1": in.aman(() -> { Daerah d = pilihDaerah("Daerah cabang:"); if (d == null) return;
                    String n = in.text("Nama cabang"); svc.tambahCabang(d.getIdDaerah(), n, in.text("Alamat")); System.out.println("  Ditambahkan."); }); break;
                case "2": in.aman(() -> { CabangBioskop c = pilihCabang("Ubah cabang:"); if (c == null) return;
                    Daerah d = pilihDaerah("Daerah baru:"); if (d == null) return;
                    String n = in.text("Nama cabang"); svc.ubahCabang(c.getIdCabang(), d.getIdDaerah(), n, in.text("Alamat")); System.out.println("  Diubah."); }); break;
                case "3": in.aman(() -> { CabangBioskop c = pilihCabang("Hapus cabang:"); if (c != null && in.yesNo("Hapus " + c.getNamaCabang() + "?")) { svc.hapusCabang(c.getIdCabang()); System.out.println("  Dihapus."); } }); break;
                case "0": return;
                default: System.out.println("  ! Pilihan tidak valid.");
            }
        }
    }

    // ---------------------------------------------------------------- studio & kursi
    private void studio() {
        while (true) {
            System.out.println("\n-- Studio & Kursi --\n1. Lihat studio  2. Tambah studio (+kursi)  3. Ubah nama  4. Hapus studio  5. Tambah kursi  0. Kembali");
            switch (in.text("Pilih")) {
                case "1": in.aman(() -> { CabangBioskop c = pilihCabang("Cabang:"); if (c != null)
                    svc.daftarStudio(c.getIdCabang()).forEach(s -> System.out.printf("  #%d %s - %d kursi%n", s.getIdStudio(), s.getNamaStudio(), s.getKapasitasKursi())); }); break;
                case "2": in.aman(() -> { CabangBioskop c = pilihCabang("Cabang:"); if (c == null) return;
                    String n = in.text("Nama studio");
                    svc.tambahStudio(c.getIdCabang(), n, in.integer("Jumlah baris (A, B, C ... ; 0 = tanpa kursi)", 0, 26), in.integer("Kursi per baris", 1, 50));
                    System.out.println("  Studio ditambahkan."); }); break;
                case "3": in.aman(() -> { Studio s = pilihStudio("Ubah studio"); if (s != null) { svc.ubahStudio(s.getIdStudio(), in.text("Nama baru")); System.out.println("  Diubah."); } }); break;
                case "4": in.aman(() -> { Studio s = pilihStudio("Hapus studio"); if (s != null && in.yesNo("Hapus " + s.getNamaStudio() + " beserta kursinya?")) { svc.hapusStudio(s.getIdStudio()); System.out.println("  Dihapus."); } }); break;
                case "5": in.aman(() -> { Studio s = pilihStudio("Tambah kursi ke studio"); if (s != null) {
                    int baru = svc.tambahKursi(s.getIdStudio(), in.integer("Jumlah baris", 1, 26), in.integer("Kursi per baris", 1, 50));
                    System.out.println("  " + baru + " kursi baru ditambahkan."); } }); break;
                case "0": return;
                default: System.out.println("  ! Pilihan tidak valid.");
            }
        }
    }

    // ---------------------------------------------------------------- film
    public void film() {
        while (true) {
            System.out.println("\n-- Film --");
            svc.daftarFilm().forEach(f -> System.out.printf("  #%d %s%n", f.getIdFilm(), f.getDetailFilm()));
            System.out.println("1. Tambah  2. Ubah  3. Hapus  0. Kembali");
            switch (in.text("Pilih")) {
                case "1": in.aman(() -> { String j = in.text("Judul"); String g = in.text("Genre"); svc.tambahFilm(j, g, in.integer("Durasi (menit)")); System.out.println("  Ditambahkan."); }); break;
                case "2": in.aman(() -> { Film f = pilihFilm("Ubah film:"); if (f == null) return;
                    String j = in.text("Judul [" + f.getJudul() + "]"); if (j.isEmpty()) j = f.getJudul();
                    String g = in.text("Genre [" + f.getGenre() + "]"); if (g.isEmpty()) g = f.getGenre();
                    svc.ubahFilm(f.getIdFilm(), j, g, in.integer("Durasi (menit)")); System.out.println("  Diubah."); }); break;
                case "3": in.aman(() -> { Film f = pilihFilm("Hapus film:"); if (f != null && in.yesNo("Hapus " + f.getJudul() + "?")) { svc.hapusFilm(f.getIdFilm()); System.out.println("  Dihapus."); } }); break;
                case "0": return;
                default: System.out.println("  ! Pilihan tidak valid.");
            }
        }
    }

    // ---------------------------------------------------------------- jadwal & harga
    private void jadwal() {
        while (true) {
            System.out.println("\n-- Jadwal tayang --");
            svc.daftarJadwal().forEach(j -> System.out.printf("  #%d %s | %s%n", j.getIdJadwal(), j.getStudio().getCabang().getNamaCabang(), Tampil.jadwal(j)));
            System.out.println("1. Tambah  2. Ubah waktu/film/studio  3. Hapus  0. Kembali");
            switch (in.text("Pilih")) {
                case "1": in.aman(() -> { Film f = pilihFilm("Film:"); if (f == null) return;
                    Studio s = pilihStudio("Studio"); if (s == null) return;
                    LocalDate tgl = in.date("Tanggal");
                    svc.tambahJadwal(f.getIdFilm(), s.getIdStudio(), tgl, in.time("Jam mulai"), in.decimal("Harga tiket")); System.out.println("  Ditambahkan."); }); break;
                case "2": in.aman(() -> { JadwalTayang j = pilihJadwal("Ubah jadwal:"); if (j == null) return;
                    Film f = pilihFilm("Film:"); if (f == null) return;
                    Studio s = pilihStudio("Studio"); if (s == null) return;
                    LocalDate tgl = in.date("Tanggal");
                    svc.ubahJadwal(j.getIdJadwal(), f.getIdFilm(), s.getIdStudio(), tgl, in.time("Jam mulai")); System.out.println("  Diubah."); }); break;
                case "3": in.aman(() -> { JadwalTayang j = pilihJadwal("Hapus jadwal:"); if (j != null && in.yesNo("Hapus jadwal ini?")) { svc.hapusJadwal(j.getIdJadwal()); System.out.println("  Dihapus."); } }); break;
                case "0": return;
                default: System.out.println("  ! Pilihan tidak valid.");
            }
        }
    }

    private void harga() {
        JadwalTayang j = pilihJadwal("Ubah harga tiket untuk jadwal:");
        if (j == null) return;
        System.out.println("Harga sekarang: " + Format.rupiah(j.getHargaTiket()));
        svc.ubahHargaTiket(j.getIdJadwal(), in.decimal("Harga baru"));
        System.out.println("  Harga diubah (pemesanan yang sudah dibuat tidak terpengaruh).");
    }

    // ---------------------------------------------------------------- laporan
    private void laporan() {
        LocalDate dari = in.date("Dari tanggal pesan");
        LaporanPenjualan l = svc.lihatLaporanPenjualan(dari, in.date("Sampai tanggal pesan"));
        System.out.println("\n===== LAPORAN PENJUALAN " + Format.tanggalPendek(l.getDari()) + " s/d " + Format.tanggalPendek(l.getSampai()) + " (pemesanan LUNAS) =====");
        System.out.printf("%-12s %10s %8s %16s %16s %16s%n", "Tanggal", "Pemesanan", "Tiket", "Tiket (Rp)", "Snack (Rp)", "Total (Rp)");
        for (LaporanHarian h : l.getHarian())
            System.out.printf("%-12s %10d %8d %16s %16s %16s%n", Format.tanggalPendek(h.getTanggal()), h.getJumlahPemesanan(), h.getJumlahTiket(),
                    Format.rupiah(h.getPendapatanTiket()), Format.rupiah(h.getPendapatanSnack()), Format.rupiah(h.getTotal()));
        System.out.printf("%-12s %10d %8d %16s %16s %16s%n", "TOTAL", l.getTotalPemesanan(), l.getTotalTiket(),
                Format.rupiah(l.getTotalPendapatanTiket()), Format.rupiah(l.getTotalPendapatanSnack()), Format.rupiah(l.getTotalPendapatan()));
        System.out.println("\nTiket terjual per film:");
        l.getPerFilm().forEach(f -> System.out.printf("  %-30s %d tiket%n", f.getJudul(), f.getJumlahTiket()));
    }

    // ---------------------------------------------------------------- pemilih
    private Daerah pilihDaerah(String j) { return in.pilih(j, svc.daftarDaerah(), Daerah::getNamaDaerah); }
    private CabangBioskop pilihCabang(String j) { return in.pilih(j, svc.daftarCabang(), CabangBioskop::getNamaCabang); }
    private Film pilihFilm(String j) { return in.pilih(j, svc.daftarFilm(), Film::getDetailFilm); }
    private JadwalTayang pilihJadwal(String j) {
        return in.pilih(j, svc.daftarJadwal(), x -> x.getStudio().getCabang().getNamaCabang() + " | " + Tampil.jadwal(x));
    }
    private Studio pilihStudio(String j) {
        CabangBioskop c = pilihCabang("Cabang untuk " + j.toLowerCase() + ":");
        return c == null ? null : in.pilih(j + ":", svc.daftarStudio(c.getIdCabang()), s -> s.getNamaStudio() + " (" + s.getKapasitasKursi() + " kursi)");
    }
}
