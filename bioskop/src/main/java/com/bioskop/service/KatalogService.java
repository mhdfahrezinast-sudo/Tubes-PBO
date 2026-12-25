package com.bioskop.service;

import com.bioskop.config.Database;
import com.bioskop.dao.*;
import com.bioskop.model.*;
import com.bioskop.util.AppException;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Data yang dipakai pelanggan/kasir saat memilih:
 * Daerah -> Cabang -> Film -> Jadwal -> Kursi (+ menu snack). Semuanya read-only.
 */
public class KatalogService {
    private final DaerahDAO daerahDAO = new DaerahDAO();
    private final CabangDAO cabangDAO = new CabangDAO();
    private final FilmDAO filmDAO = new FilmDAO();
    private final JadwalDAO jadwalDAO = new JadwalDAO();
    private final KursiDAO kursiDAO = new KursiDAO();
    private final MenuSnackDAO menuDAO = new MenuSnackDAO();
    private final PemesananService pemesananService = new PemesananService();

    public List<Daerah> getDaftarDaerah() { return Database.read(daerahDAO::findAll); }

    public List<CabangBioskop> getCabangByDaerah(int idDaerah) {
        return Database.read(c -> cabangDAO.findByDaerah(c, idDaerah));
    }

    /** Film yang punya jadwal mendatang di cabang tsb. */
    public List<Film> getFilmTayang(int idCabang) {
        return Database.read(c -> filmDAO.findTayangDiCabang(c, idCabang, LocalDateTime.now()));
    }

    public List<JadwalTayang> getJadwal(int idFilm, int idCabang) {
        return Database.read(c -> jadwalDAO.findMendatang(c, idFilm, idCabang, LocalDateTime.now()));
    }

    public JadwalTayang getJadwalById(int idJadwal) {
        return Database.read(c -> jadwalDAO.findById(c, idJadwal))
                .orElseThrow(() -> new AppException("Jadwal tidak ditemukan."));
    }

    /** Semua kursi di studio milik jadwal tsb (tersedia maupun terisi). */
    public List<Kursi> getSemuaKursi(int idJadwal) {
        return Database.read(c -> {
            JadwalTayang j = jadwalDAO.findById(c, idJadwal)
                    .orElseThrow(() -> new AppException("Jadwal tidak ditemukan."));
            return kursiDAO.findByStudio(c, j.getStudio().getIdStudio());
        });
    }

    /** Kursi yang masih kosong. Sekaligus melepas pemesanan kadaluarsa agar kursinya bebas kembali. */
    public List<Kursi> getKursiTersedia(int idJadwal) {
        return Database.tx(c -> {
            pemesananService.batalkanKadaluarsa(c);
            JadwalTayang j = jadwalDAO.findById(c, idJadwal)
                    .orElseThrow(() -> new AppException("Jadwal tidak ditemukan."));
            return kursiDAO.findTersedia(c, j.getStudio().getIdStudio(), idJadwal);
        });
    }

    public boolean cekTersedia(int idKursi, int idJadwal) {
        return getKursiTersedia(idJadwal).stream().anyMatch(k -> k.getIdKursi() == idKursi);
    }

    public List<MenuSnack> getMenuSnack() { return Database.read(menuDAO::findAll); }
}
