package com.bioskop.service;

import com.bioskop.config.Database;
import com.bioskop.dao.*;
import com.bioskop.model.*;
import com.bioskop.util.AppException;
import com.bioskop.util.Validator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Aksi milik aktor Administrator:
 * kelola daerah & cabang, film, jadwal & studio, harga tiket, dan lihat laporan penjualan.
 */
public class AdministratorService {
    private final Administrator admin;
    private final DaerahDAO daerahDAO = new DaerahDAO();
    private final CabangDAO cabangDAO = new CabangDAO();
    private final StudioDAO studioDAO = new StudioDAO();
    private final KursiDAO kursiDAO = new KursiDAO();
    private final FilmDAO filmDAO = new FilmDAO();
    private final JadwalDAO jadwalDAO = new JadwalDAO();
    private final LaporanDAO laporanDAO = new LaporanDAO();

    public AdministratorService(Administrator admin) { this.admin = admin; }

    // ================================================================ Daerah
    public List<Daerah> daftarDaerah() { return Database.read(daerahDAO::findAll); }

    public int tambahDaerah(String nama) {
        String n = Validator.notBlank(nama, "Nama daerah");
        return Database.tx(c -> daerahDAO.insert(c, n));
    }
    public void ubahDaerah(int idDaerah, String nama) {
        String n = Validator.notBlank(nama, "Nama daerah");
        Database.txRun(c -> { wajibAda(daerahDAO.findById(c, idDaerah).isPresent(), "Daerah"); daerahDAO.update(c, idDaerah, n); });
    }
    public void hapusDaerah(int idDaerah) {
        Database.txRun(c -> { if (daerahDAO.delete(c, idDaerah) == 0) throw new AppException("Daerah tidak ditemukan."); });
    }

    // ================================================================ Cabang
    public List<CabangBioskop> daftarCabang() { return Database.read(cabangDAO::findAll); }

    public int tambahCabang(int idDaerah, String nama, String alamat) {
        String n = Validator.notBlank(nama, "Nama cabang");
        return Database.tx(c -> {
            wajibAda(daerahDAO.findById(c, idDaerah).isPresent(), "Daerah");
            return cabangDAO.insert(c, idDaerah, admin.getIdAdmin(), n, alamat == null ? "" : alamat.trim());
        });
    }
    public void ubahCabang(int idCabang, int idDaerah, String nama, String alamat) {
        String n = Validator.notBlank(nama, "Nama cabang");
        Database.txRun(c -> {
            wajibAda(cabangDAO.findById(c, idCabang).isPresent(), "Cabang");
            wajibAda(daerahDAO.findById(c, idDaerah).isPresent(), "Daerah");
            cabangDAO.update(c, idCabang, idDaerah, admin.getIdAdmin(), n, alamat == null ? "" : alamat.trim());
        });
    }
    public void hapusCabang(int idCabang) {
        Database.txRun(c -> { if (cabangDAO.delete(c, idCabang) == 0) throw new AppException("Cabang tidak ditemukan."); });
    }

    // ================================================================ Studio & Kursi
    public List<Studio> daftarStudio(int idCabang) { return Database.read(c -> studioDAO.findByCabang(c, idCabang)); }

    public List<Kursi> daftarKursi(int idStudio) { return Database.read(c -> kursiDAO.findByStudio(c, idStudio)); }

    /** Membuat studio sekaligus kursinya (baris A.. sebanyak jumlahBaris, masing-masing kursiPerBaris kursi). */
    public int tambahStudio(int idCabang, String nama, int jumlahBaris, int kursiPerBaris) {
        String n = Validator.notBlank(nama, "Nama studio");
        return Database.tx(c -> {
            wajibAda(cabangDAO.findById(c, idCabang).isPresent(), "Cabang");
            int id = studioDAO.insert(c, idCabang, n);
            if (jumlahBaris > 0) buatKursi(c, id, jumlahBaris, kursiPerBaris);
            return id;
        });
    }
    public void ubahStudio(int idStudio, String nama) {
        String n = Validator.notBlank(nama, "Nama studio");
        Database.txRun(c -> { wajibAda(studioDAO.findById(c, idStudio).isPresent(), "Studio"); studioDAO.update(c, idStudio, n); });
    }
    /** Menghapus studio beserta kursinya. Gagal (dan dibatalkan semua) bila studio sudah punya jadwal/tiket. */
    public void hapusStudio(int idStudio) {
        Database.txRun(c -> {
            wajibAda(studioDAO.lock(c, idStudio), "Studio");
            kursiDAO.deleteByStudio(c, idStudio);
            studioDAO.delete(c, idStudio);
        });
    }
    /** Menambah kursi ke studio (kursi yang sudah ada dilewati). @return jumlah kursi baru. */
    public int tambahKursi(int idStudio, int jumlahBaris, int kursiPerBaris) {
        return Database.tx(c -> {
            wajibAda(studioDAO.lock(c, idStudio), "Studio");
            return buatKursi(c, idStudio, jumlahBaris, kursiPerBaris);
        });
    }
    public void hapusKursi(int idKursi) {
        Database.txRun(c -> { if (kursiDAO.delete(c, idKursi) == 0) throw new AppException("Kursi tidak ditemukan."); });
    }

    private int buatKursi(java.sql.Connection c, int idStudio, int jumlahBaris, int kursiPerBaris) throws java.sql.SQLException {
        if (jumlahBaris < 1 || jumlahBaris > 26) throw new AppException("Jumlah baris harus 1 - 26.");
        if (kursiPerBaris < 1 || kursiPerBaris > 50) throw new AppException("Kursi per baris harus 1 - 50.");
        int baru = 0;
        for (int b = 0; b < jumlahBaris; b++)
            for (int n = 1; n <= kursiPerBaris; n++)
                if (kursiDAO.insertJikaBelumAda(c, idStudio, (char) ('A' + b), n)) baru++;
        return baru;
    }

    // ================================================================ Film
    public List<Film> daftarFilm() { return Database.read(filmDAO::findAll); }

    public int tambahFilm(String judul, String genre, int durasiMenit) {
        String j = Validator.notBlank(judul, "Judul film");
        Validator.positive(durasiMenit, "Durasi");
        return Database.tx(c -> filmDAO.insert(c, admin.getIdAdmin(), j, genre == null ? "" : genre.trim(), durasiMenit));
    }
    public void ubahFilm(int idFilm, String judul, String genre, int durasiMenit) {
        String j = Validator.notBlank(judul, "Judul film");
        Validator.positive(durasiMenit, "Durasi");
        Database.txRun(c -> {
            wajibAda(filmDAO.findById(c, idFilm).isPresent(), "Film");
            filmDAO.update(c, idFilm, admin.getIdAdmin(), j, genre == null ? "" : genre.trim(), durasiMenit);
        });
    }
    public void hapusFilm(int idFilm) {
        Database.txRun(c -> { if (filmDAO.delete(c, idFilm) == 0) throw new AppException("Film tidak ditemukan."); });
    }

    // ================================================================ Jadwal & Harga
    public List<JadwalTayang> daftarJadwal() { return Database.read(jadwalDAO::findAll); }

    public int tambahJadwal(int idFilm, int idStudio, LocalDate tanggal, LocalTime jam, BigDecimal harga) {
        Validator.positive(harga, "Harga tiket");
        return Database.tx(c -> {
            Film f = filmDAO.findById(c, idFilm).orElseThrow(() -> new AppException("Film tidak ditemukan."));
            wajibAda(studioDAO.lock(c, idStudio), "Studio");
            validasiWaktu(c, idStudio, tanggal, jam, f.getDurasiMenit(), 0);
            return jadwalDAO.insert(c, idFilm, idStudio, tanggal, jam, harga);
        });
    }

    public void ubahJadwal(int idJadwal, int idFilm, int idStudio, LocalDate tanggal, LocalTime jam) {
        Database.txRun(c -> {
            wajibAda(jadwalDAO.lock(c, idJadwal), "Jadwal");
            if (jadwalDAO.countTiketAktif(c, idJadwal) > 0)
                throw new AppException("Jadwal sudah memiliki tiket aktif, jadi tidak bisa diubah. Hanya harga yang bisa diubah.");
            Film f = filmDAO.findById(c, idFilm).orElseThrow(() -> new AppException("Film tidak ditemukan."));
            wajibAda(studioDAO.lock(c, idStudio), "Studio");
            validasiWaktu(c, idStudio, tanggal, jam, f.getDurasiMenit(), idJadwal);
            jadwalDAO.update(c, idJadwal, idFilm, idStudio, tanggal, jam);
        });
    }

    /** Use case: Mengelola Harga Tiket. Pemesanan yang sudah dibuat tidak berubah totalnya. */
    public void ubahHargaTiket(int idJadwal, BigDecimal hargaBaru) {
        Validator.positive(hargaBaru, "Harga tiket");
        Database.txRun(c -> {
            wajibAda(jadwalDAO.findById(c, idJadwal).isPresent(), "Jadwal");
            jadwalDAO.updateHarga(c, idJadwal, hargaBaru);
        });
    }

    public void hapusJadwal(int idJadwal) {
        Database.txRun(c -> {
            wajibAda(jadwalDAO.lock(c, idJadwal), "Jadwal");
            if (jadwalDAO.countTiketAktif(c, idJadwal) > 0)
                throw new AppException("Jadwal sudah memiliki tiket aktif, tidak dapat dihapus.");
            jadwalDAO.delete(c, idJadwal);
        });
    }

    private void validasiWaktu(java.sql.Connection c, int idStudio, LocalDate tgl, LocalTime jam, int durasi, int excludeId)
            throws java.sql.SQLException {
        if (tgl == null || jam == null) throw new AppException("Tanggal dan jam wajib diisi.");
        if (!LocalDateTime.of(tgl, jam).isAfter(LocalDateTime.now()))
            throw new AppException("Jadwal harus di masa depan.");
        if (jadwalDAO.countBentrok(c, idStudio, tgl, jam, durasi, excludeId) > 0)
            throw new AppException("Jadwal bentrok dengan film lain di studio yang sama pada waktu tersebut.");
    }

    // ================================================================ Laporan
    /** Laporan penjualan (pemesanan LUNAS) pada rentang tanggal pesan, inklusif. */
    public LaporanPenjualan lihatLaporanPenjualan(LocalDate dari, LocalDate sampai) {
        return lihatLaporanPenjualan(dari, sampai, 0);
    }

    /** @param idCabang 0 untuk semua cabang. */
    public LaporanPenjualan lihatLaporanPenjualan(LocalDate dari, LocalDate sampai, int idCabang) {
        if (dari == null || sampai == null) throw new AppException("Rentang tanggal wajib diisi.");
        if (sampai.isBefore(dari)) throw new AppException("Tanggal akhir tidak boleh sebelum tanggal awal.");
        return Database.read(c -> new LaporanPenjualan(dari, sampai,
                laporanDAO.harian(c, dari, sampai, idCabang), laporanDAO.perFilm(c, dari, sampai, idCabang)));
    }

    public Administrator getAdmin() { return admin; }

    private static void wajibAda(boolean ada, String nama) {
        if (!ada) throw new AppException(nama + " tidak ditemukan.");
    }
}
