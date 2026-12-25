package com.bioskop;

import com.bioskop.config.Database;
import com.bioskop.enums.Role;
import com.bioskop.enums.StatusBayar;
import com.bioskop.enums.StatusSnack;
import com.bioskop.model.*;
import com.bioskop.payment.BayarNonTunai;
import com.bioskop.service.*;
import com.bioskop.util.AppException;
import com.bioskop.util.JdbcHelper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.*;

/**
 * Uji asap (tanpa JUnit) seluruh alur utama terhadap database nyata.
 * JANGAN dijalankan ke database produksi: pakai database khusus tes yang sudah diisi schema.sql + seed.sql.
 *   java -Ddb.url=jdbc:mysql://localhost:3306/bioskop_test -Ddb.user=root -Ddb.password=... -cp ... com.bioskop.SmokeTest
 */
public class SmokeTest {
    static int ok = 0, fail = 0;

    static void check(String nama, boolean kondisi) {
        if (kondisi) { ok++; System.out.println("  [OK]   " + nama); }
        else { fail++; System.out.println("  [GAGAL] " + nama); }
    }

    static void harusGagal(String nama, Runnable r, String potonganPesan) {
        try { r.run(); check(nama + " (seharusnya ditolak)", false); }
        catch (AppException e) {
            boolean cocok = potonganPesan == null || e.getMessage().toLowerCase().contains(potonganPesan.toLowerCase());
            if (!cocok) System.out.println("      pesan: " + e.getMessage());
            check(nama, cocok);
        }
    }

    static BigDecimal bd(long v) { return BigDecimal.valueOf(v); }

    public static void main(String[] args) throws Exception {
        AuthService auth = new AuthService();
        KatalogService katalog = new KatalogService();

        System.out.println("== 1. Login & registrasi");
        Administrator admin = (Administrator) auth.login("admin@bioskop.com", "admin123", Role.ADMINISTRATOR);
        Kasir kasir = (Kasir) auth.login("kasir@bioskop.com", "kasir123", Role.KASIR);
        PetugasMakanan petugas = (PetugasMakanan) auth.login("petugas@bioskop.com", "petugas123", Role.PETUGAS_MAKANAN);
        Pelanggan demo = (Pelanggan) auth.login("pelanggan@bioskop.com", "pelanggan123", Role.PELANGGAN);
        check("login 4 peran berhasil", admin != null && kasir != null && petugas != null && demo != null);
        harusGagal("password salah ditolak", () -> auth.login("admin@bioskop.com", "salah", Role.ADMINISTRATOR), "salah");
        harusGagal("email milik peran lain ditolak", () -> auth.login("admin@bioskop.com", "admin123", Role.KASIR), "salah");
        harusGagal("akun walk-in tidak bisa login", () -> auth.login("walkin@bioskop.local", "DISABLED", Role.PELANGGAN), "salah");
        String emailBaru = "uji" + System.currentTimeMillis() + "@mail.com";
        Pelanggan baru = auth.registrasiAkun("Budi Uji", emailBaru, "08123456789", "rahasia1");
        check("registrasi pelanggan baru", baru.getIdPelanggan() > 0);
        check("password tersimpan sebagai hash", !baru.getPassword().equals("rahasia1") && baru.getPassword().startsWith("pbkdf2$"));
        harusGagal("email duplikat ditolak", () -> auth.registrasiAkun("X", emailBaru, null, "rahasia1"), "sudah terdaftar");
        harusGagal("email tidak valid ditolak", () -> auth.registrasiAkun("X", "bukan-email", null, "rahasia1"), "email");
        harusGagal("password pendek ditolak", () -> auth.registrasiAkun("X", "a" + emailBaru, null, "123"), "password");
        check("login pelanggan baru", auth.login(emailBaru, "rahasia1", Role.PELANGGAN).getId() == baru.getIdPelanggan());

        System.out.println("== 2. Katalog (daerah -> cabang -> film -> jadwal -> kursi)");
        List<Daerah> daerah = katalog.getDaftarDaerah();
        List<CabangBioskop> cabang = katalog.getCabangByDaerah(daerah.stream().filter(d -> d.getNamaDaerah().equals("Jakarta")).findFirst().get().getIdDaerah());
        check("Jakarta punya 2 cabang", cabang.size() == 2);
        CabangBioskop gi = cabang.stream().filter(c -> c.getNamaCabang().contains("Grand")).findFirst().get();
        List<Film> film = katalog.getFilmTayang(gi.getIdCabang());
        check("film tayang di Grand Indonesia = 3", film.size() == 3);
        Film petualangan = film.stream().filter(f -> f.getJudul().startsWith("Petualangan")).findFirst().get();
        List<JadwalTayang> jadwal = katalog.getJadwal(petualangan.getIdFilm(), gi.getIdCabang());
        check("jadwal Petualangan di GI = 1", jadwal.size() == 1);
        JadwalTayang j = jadwal.get(0);
        check("studio punya 40 kursi, semua tersedia", katalog.getSemuaKursi(j.getIdJadwal()).size() == 40
                && katalog.getKursiTersedia(j.getIdJadwal()).size() == 40);

        System.out.println("== 3. Pemesanan online + snack + pembayaran");
        PelangganService pl = new PelangganService(demo);
        List<Kursi> tersedia = katalog.getKursiTersedia(j.getIdJadwal());
        Kursi k1 = tersedia.get(0), k2 = tersedia.get(1), k3 = tersedia.get(2);
        Pemesanan p1 = pl.pesanTiket(j.getIdJadwal(), List.of(k1.getIdKursi(), k2.getIdKursi()));
        check("status awal PENDING", p1.getStatusBayar() == StatusBayar.PENDING);
        check("total = 2 x harga tiket", p1.getTotalBayar().compareTo(j.getHargaTiket().multiply(bd(2))) == 0);
        check("2 tiket terbuat", p1.getTiket().size() == 2);
        check("hitungTotal() == totalBayar", p1.hitungTotal().compareTo(p1.getTotalBayar()) == 0);
        check("kursi terpesan hilang dari daftar tersedia", katalog.getKursiTersedia(j.getIdJadwal()).size() == 38);
        harusGagal("kursi ganda ditolak", () -> new PelangganService(baru).pesanTiket(j.getIdJadwal(), List.of(k1.getIdKursi())), "sudah dipesan");
        harusGagal("tanpa kursi ditolak", () -> pl.pesanTiket(j.getIdJadwal(), List.of()), "minimal");
        harusGagal("kursi studio lain ditolak", () -> {
            JadwalTayang lain = katalog.getJadwalById(3);   // jadwal 3 ada di Studio 2 (beda studio dengan jadwal 1)
            int kursiStudioLain = katalog.getSemuaKursi(lain.getIdJadwal()).get(0).getIdKursi();
            pl.pesanTiket(j.getIdJadwal(), List.of(kursiStudioLain));
        }, "bukan milik");
        harusGagal("lebih dari 10 kursi ditolak", () -> pl.pesanTiket(j.getIdJadwal(),
                katalog.getSemuaKursi(j.getIdJadwal()).stream().limit(11).map(Kursi::getIdKursi).toList()), "maksimal");

        MenuSnack popcorn = katalog.getMenuSnack().stream().filter(m -> m.getNamaSnack().contains("Caramel")).findFirst().get();
        int stokAwal = popcorn.getStok();
        PesananSnack ps = pl.beliSnack(p1.getIdPemesanan(), popcorn.getIdSnack(), 2);
        check("subtotal snack benar", ps.getSubtotal().compareTo(popcorn.getHarga().multiply(bd(2))) == 0);
        check("stok berkurang 2", katalog.getMenuSnack().stream().filter(m -> m.getIdSnack() == popcorn.getIdSnack()).findFirst().get().getStok() == stokAwal - 2);
        PetugasMakananService pmAwal = new PetugasMakananService(petugas);
        int idMenuLangka = pmAwal.tambahMenu("Snack Langka", bd(5000), 2);
        harusGagal("snack melebihi stok ditolak", () -> pl.beliSnack(p1.getIdPemesanan(), idMenuLangka, 3), "stok");
        check("stok tidak berubah saat pembelian ditolak", pmAwal.daftarMenu().stream().filter(m -> m.getIdSnack() == idMenuLangka).findFirst().get().getStok() == 2);
        pmAwal.hapusMenu(idMenuLangka);
        harusGagal("lebih dari 20 per item ditolak", () -> pl.beliSnack(p1.getIdPemesanan(), popcorn.getIdSnack(), 21), "maksimal");
        harusGagal("jumlah snack 0 ditolak", () -> pl.beliSnack(p1.getIdPemesanan(), popcorn.getIdSnack(), 0), "lebih dari 0");
        Pemesanan p1b = new PemesananService().getPemesanan(p1.getIdPemesanan());
        BigDecimal totalSeharusnya = j.getHargaTiket().multiply(bd(2)).add(popcorn.getHarga().multiply(bd(2)));
        check("total pemesanan ikut bertambah", p1b.getTotalBayar().compareTo(totalSeharusnya) == 0);
        check("hitungTotal() tiket + snack konsisten", p1b.hitungTotal().compareTo(p1b.getTotalBayar()) == 0);

        harusGagal("cetak e-tiket sebelum lunas ditolak", () -> pl.cetakETiket(p1.getIdPemesanan()), "lunas");
        harusGagal("pelanggan lain tidak boleh membayar pesanan orang", () -> new PelangganService(baru).bayarTiket(p1.getIdPemesanan(), new BayarNonTunai()), "bukan milik");
        Pemesanan dibayar = pl.bayarTiket(p1.getIdPemesanan(), new BayarNonTunai());
        check("setelah bayar tetap PENDING (menunggu kasir)", dibayar.getStatusBayar() == StatusBayar.PENDING);
        check("metode tercatat NON_TUNAI", dibayar.getMetodePembayaran() != null && dibayar.getMetodePembayaran().getNama().equals("NON_TUNAI"));
        harusGagal("tidak bisa bayar dua kali", () -> pl.bayarTiket(p1.getIdPemesanan(), new BayarNonTunai()), "sudah diajukan");
        harusGagal("snack ditolak setelah bayar diajukan", () -> pl.beliSnack(p1.getIdPemesanan(), popcorn.getIdSnack(), 1), "sudah diajukan");
        harusGagal("pelanggan tidak bisa batal setelah bayar diajukan", () -> pl.batalkanPesanan(p1.getIdPemesanan()), "kasir");

        System.out.println("== 4. Kasir verifikasi, cetak tiket");
        KasirService ks = new KasirService(kasir);
        check("pesanan muncul di daftar menunggu kasir", ks.daftarMenungguPembayaran().stream().anyMatch(p -> p.getIdPemesanan() == p1.getIdPemesanan()));
        Pemesanan lunas = ks.verifikasiPembayaran(p1.getIdPemesanan(), true);
        check("status LUNAS", lunas.getStatusBayar() == StatusBayar.LUNAS);
        check("id_kasir tercatat", lunas.getIdKasir() != null && lunas.getIdKasir() == kasir.getIdKasir());
        harusGagal("verifikasi ulang ditolak", () -> ks.verifikasiPembayaran(p1.getIdPemesanan(), true), "sudah berstatus");
        List<String> etiket = pl.cetakETiket(p1.getIdPemesanan());
        check("2 e-tiket tercetak", etiket.size() == 2 && etiket.get(0).contains("E-TIKET") && etiket.get(0).contains("Petualangan"));
        List<String> fisik = ks.cetakTiketFisik(p1.getIdPemesanan());
        check("tiket fisik tercetak", fisik.size() == 2 && fisik.get(0).contains("TIKET FISIK"));
        check("status cetak jadi SUDAH_DICETAK", new PemesananService().getPemesanan(p1.getIdPemesanan()).getTiket().stream()
                .allMatch(t -> t.getStatusCetak().name().equals("SUDAH_DICETAK")));
        harusGagal("pelanggan lain tidak bisa cetak tiket orang", () -> new PelangganService(baru).cetakETiket(p1.getIdPemesanan()), "bukan milik");

        System.out.println("== 5. Petugas makanan");
        PetugasMakananService pm = new PetugasMakananService(petugas);
        check("snack lunas masuk antrian", pm.daftarAntrianSnack().stream().anyMatch(s -> s.getIdPesananSnack() == ps.getIdPesananSnack()));
        check("DIPESAN -> DIPROSES", pm.prosesPesananSnack(ps.getIdPesananSnack()).getStatus() == StatusSnack.DIPROSES);
        check("DIPROSES -> SELESAI", pm.prosesPesananSnack(ps.getIdPesananSnack()).getStatus() == StatusSnack.SELESAI);
        harusGagal("snack SELESAI tidak bisa diproses lagi", () -> pm.prosesPesananSnack(ps.getIdPesananSnack()), "selesai");
        check("snack selesai keluar dari antrian", pm.daftarAntrianSnack().stream().noneMatch(s -> s.getIdPesananSnack() == ps.getIdPesananSnack()));
        int idMenuBaru = pm.tambahMenu("Hotdog", bd(25000), 10);
        pm.ubahMenu(idMenuBaru, "Hotdog Jumbo", bd(28000), 12);
        check("menu snack dikelola (tambah/ubah)", pm.daftarMenu().stream().anyMatch(m -> m.getNamaSnack().equals("Hotdog Jumbo") && m.getStok() == 12));
        pm.hapusMenu(idMenuBaru);
        check("menu snack dihapus", pm.daftarMenu().stream().noneMatch(m -> m.getIdSnack() == idMenuBaru));
        harusGagal("menu yang sudah dipakai tidak bisa dihapus", () -> pm.hapusMenu(popcorn.getIdSnack()), "dipakai");
        harusGagal("harga negatif ditolak", () -> pm.tambahMenu("X", bd(-1), 1), "harga");

        System.out.println("== 6. Kasir offline (walk-in, tunai)");
        Pemesanan off = ks.layaniPemesananOffline(null, j.getIdJadwal(), List.of(k3.getIdKursi()));
        check("walk-in memakai pelanggan id 1 & kasir tercatat", off.getIdPelanggan() == 1 && off.getIdKasir() == kasir.getIdKasir());
        harusGagal("verifikasi tanpa pengajuan ditolak", () -> ks.verifikasiPembayaran(off.getIdPemesanan(), true), "belum mengajukan");
        ks.tambahSnack(off.getIdPemesanan(), popcorn.getIdSnack(), 1);
        Pemesanan offLunas = ks.terimaPembayaranTunai(off.getIdPemesanan());
        check("tunai langsung LUNAS", offLunas.getStatusBayar() == StatusBayar.LUNAS && offLunas.getMetodePembayaran().getNama().equals("TUNAI"));
        check("tiket fisik offline tercetak", ks.cetakTiketFisikByKode(offLunas.getTiket().get(0).getKodeTiket().toLowerCase()).contains(offLunas.getTiket().get(0).getKodeTiket()));
        harusGagal("kode tiket asal-asalan ditolak", () -> ks.cetakTiketFisikByKode("TKT-XXXXXXXX"), "tidak ditemukan");

        System.out.println("== 7. Pembatalan mengembalikan kursi & stok");
        int stokSebelum = katalog.getMenuSnack().stream().filter(m -> m.getIdSnack() == popcorn.getIdSnack()).findFirst().get().getStok();
        Kursi k4 = katalog.getKursiTersedia(j.getIdJadwal()).get(0);
        Pemesanan p2 = pl.pesanTiket(j.getIdJadwal(), List.of(k4.getIdKursi()));
        pl.beliSnack(p2.getIdPemesanan(), popcorn.getIdSnack(), 3);
        check("stok berkurang 3 setelah pesan", katalog.getMenuSnack().stream().filter(m -> m.getIdSnack() == popcorn.getIdSnack()).findFirst().get().getStok() == stokSebelum - 3);
        check("pembatalan pelanggan -> BATAL", pl.batalkanPesanan(p2.getIdPemesanan()).getStatusBayar() == StatusBayar.BATAL);
        check("stok snack kembali", katalog.getMenuSnack().stream().filter(m -> m.getIdSnack() == popcorn.getIdSnack()).findFirst().get().getStok() == stokSebelum);
        check("kursi bebas lagi", katalog.cekTersedia(k4.getIdKursi(), j.getIdJadwal()));
        Pemesanan p3 = pl.pesanTiket(j.getIdJadwal(), List.of(k4.getIdKursi()));
        check("kursi bekas pesanan batal bisa dipesan ulang", p3.getStatusBayar() == StatusBayar.PENDING);
        pl.bayarTiket(p3.getIdPemesanan(), new BayarNonTunai());
        check("kasir menolak pembayaran -> BATAL", ks.verifikasiPembayaran(p3.getIdPemesanan(), false).getStatusBayar() == StatusBayar.BATAL);
        harusGagal("pesanan BATAL tidak bisa dicetak", () -> new KasirService(kasir).cetakTiketFisik(p3.getIdPemesanan()), "lunas");

        System.out.println("== 8. Pemesanan kadaluarsa");
        Kursi k5 = katalog.getKursiTersedia(j.getIdJadwal()).get(0);
        Pemesanan p4 = pl.pesanTiket(j.getIdJadwal(), List.of(k5.getIdKursi()));
        Database.txRun(c -> JdbcHelper.update(c, "UPDATE pemesanan SET tanggal_pesan = ? WHERE id_pemesanan = ?",
                java.time.LocalDateTime.now().minusHours(2), p4.getIdPemesanan()));
        check("kursi pesanan kadaluarsa kembali tersedia", katalog.cekTersedia(k5.getIdKursi(), j.getIdJadwal()));
        check("pesanan kadaluarsa berstatus BATAL", new PemesananService().getPemesanan(p4.getIdPemesanan()).getStatusBayar() == StatusBayar.BATAL);

        System.out.println("== 9. Dua orang memesan kursi yang sama bersamaan");
        Kursi rebutan = katalog.getKursiTersedia(j.getIdJadwal()).get(0);
        ExecutorService pool = Executors.newFixedThreadPool(6);
        CountDownLatch mulai = new CountDownLatch(1);
        List<Future<Boolean>> hasil = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            final Pelanggan siapa = (i % 2 == 0) ? demo : baru;
            hasil.add(pool.submit(() -> {
                mulai.await();
                try { new PelangganService(siapa).pesanTiket(j.getIdJadwal(), List.of(rebutan.getIdKursi())); return true; }
                catch (AppException e) { return false; }
            }));
        }
        mulai.countDown();
        int sukses = 0;
        for (Future<Boolean> f : hasil) if (f.get()) sukses++;
        pool.shutdown();
        check("dari 6 percobaan serentak hanya 1 yang berhasil (hasil: " + sukses + ")", sukses == 1);

        System.out.println("== 10. Administrator");
        AdministratorService as = new AdministratorService(admin);
        int idDaerah = as.tambahDaerah("Surabaya " + System.currentTimeMillis());
        int idCabang = as.tambahCabang(idDaerah, "Cabang Uji", "Jl. Uji 1");
        int idStudio = as.tambahStudio(idCabang, "Studio Uji", 3, 4);
        check("studio baru punya 12 kursi (3x4)", as.daftarKursi(idStudio).size() == 12);
        check("kapasitas dihitung dari kursi", as.daftarStudio(idCabang).get(0).getKapasitasKursi() == 12);
        check("tambah kursi tidak menggandakan yang sudah ada", as.tambahKursi(idStudio, 3, 5) == 3);
        int idFilm = as.tambahFilm("Film Uji", "Aksi", 100);
        LocalDate besok = LocalDate.now().plusDays(3);
        int idJadwal = as.tambahJadwal(idFilm, idStudio, besok, LocalTime.of(10, 0), bd(60000));
        harusGagal("jadwal bentrok ditolak", () -> as.tambahJadwal(idFilm, idStudio, besok, LocalTime.of(11, 0), bd(60000)), "bentrok");
        int idJadwal2 = as.tambahJadwal(idFilm, idStudio, besok, LocalTime.of(12, 0), bd(60000));
        check("jadwal tidak bentrok (setelah film selesai) diterima", idJadwal2 > 0);
        harusGagal("jadwal masa lalu ditolak", () -> as.tambahJadwal(idFilm, idStudio, LocalDate.now().minusDays(1), LocalTime.of(10, 0), bd(1)), "masa depan");
        harusGagal("harga nol ditolak", () -> as.tambahJadwal(idFilm, idStudio, besok, LocalTime.of(20, 0), bd(0)), "harga");
        as.ubahHargaTiket(idJadwal, bd(75000));
        check("harga tiket berubah", katalog.getJadwalById(idJadwal).getHargaTiket().compareTo(bd(75000)) == 0);
        Pemesanan pj = new PelangganService(baru).pesanTiket(idJadwal, List.of(as.daftarKursi(idStudio).get(0).getIdKursi()));
        check("pemesanan memakai harga baru", pj.getTotalBayar().compareTo(bd(75000)) == 0);
        as.ubahHargaTiket(idJadwal, bd(99000));
        check("harga naik tidak mengubah total pesanan lama", new PemesananService().getPemesanan(pj.getIdPemesanan()).getTotalBayar().compareTo(bd(75000)) == 0);
        harusGagal("jadwal bertiket tidak bisa diubah waktunya", () -> as.ubahJadwal(idJadwal, idFilm, idStudio, besok, LocalTime.of(15, 0)), "tiket aktif");
        harusGagal("jadwal bertiket tidak bisa dihapus", () -> as.hapusJadwal(idJadwal), "tiket aktif");
        as.hapusJadwal(idJadwal2);
        check("jadwal tanpa tiket bisa dihapus", as.daftarJadwal().stream().noneMatch(x -> x.getIdJadwal() == idJadwal2));
        harusGagal("cabang yang punya studio tidak bisa dihapus", () -> as.hapusCabang(idCabang), "dipakai");
        harusGagal("studio yang punya jadwal tidak bisa dihapus", () -> as.hapusStudio(idStudio), "dipakai");
        check("kursi studio tetap utuh setelah hapus studio gagal (rollback)", as.daftarKursi(idStudio).size() == 15);
        harusGagal("film yang punya jadwal tidak bisa dihapus", () -> as.hapusFilm(idFilm), "dipakai");

        System.out.println("== 11. Laporan penjualan");
        LaporanPenjualan lap = as.lihatLaporanPenjualan(LocalDate.now(), LocalDate.now());
        // LUNAS hari ini: p1 (2 tiket + 2 snack) dan off (1 tiket + 1 snack)
        BigDecimal tiketSeharusnya = j.getHargaTiket().multiply(bd(3));
        BigDecimal snackSeharusnya = popcorn.getHarga().multiply(bd(3));
        check("jumlah pemesanan lunas = 2", lap.getTotalPemesanan() == 2);
        check("jumlah tiket = 3", lap.getTotalTiket() == 3);
        check("pendapatan tiket benar", lap.getTotalPendapatanTiket().compareTo(tiketSeharusnya) == 0);
        check("pendapatan snack benar", lap.getTotalPendapatanSnack().compareTo(snackSeharusnya) == 0);
        check("total = tiket + snack", lap.getTotalPendapatan().compareTo(tiketSeharusnya.add(snackSeharusnya)) == 0);
        check("laporan per film: Petualangan 3 tiket", lap.getPerFilm().size() == 1 && lap.getPerFilm().get(0).getJumlahTiket() == 3);
        harusGagal("rentang tanggal terbalik ditolak", () -> as.lihatLaporanPenjualan(LocalDate.now(), LocalDate.now().minusDays(1)), "sebelum");

        System.out.println("\nHASIL: " + ok + " lulus, " + fail + " gagal");
        System.exit(fail == 0 ? 0 : 1);
    }
}
