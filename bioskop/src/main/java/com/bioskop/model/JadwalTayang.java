package com.bioskop.model;

import java.util.List;
import com.bioskop.service.KatalogService;
import com.bioskop.util.Format;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class JadwalTayang {
    private int idJadwal;
    private LocalDate tanggal;
    private LocalTime jamMulai;
    private BigDecimal hargaTiket;
    private Film film;
    private Studio studio;

    public JadwalTayang() {}

    public LocalDateTime getWaktuMulai() { return LocalDateTime.of(tanggal, jamMulai); }
    public LocalDateTime getWaktuSelesai() { return getWaktuMulai().plusMinutes(film.getDurasiMenit()); }

    public int getIdJadwal() { return idJadwal; }
    public void setIdJadwal(int idJadwal) { this.idJadwal = idJadwal; }
    public LocalDate getTanggal() { return tanggal; }
    public void setTanggal(LocalDate tanggal) { this.tanggal = tanggal; }
    public LocalTime getJamMulai() { return jamMulai; }
    public void setJamMulai(LocalTime jamMulai) { this.jamMulai = jamMulai; }
    public BigDecimal getHargaTiket() { return hargaTiket; }
    public void setHargaTiket(BigDecimal hargaTiket) { this.hargaTiket = hargaTiket; }
    public Film getFilm() { return film; }
    public void setFilm(Film film) { this.film = film; }
    public Studio getStudio() { return studio; }
    public void setStudio(Studio studio) { this.studio = studio; }

    public List<Kursi> getKursiTersedia() { return new KatalogService().getKursiTersedia(idJadwal); }

    @Override public String toString() {
        return Format.tanggalPendek(tanggal) + " " + Format.jam(jamMulai)
                + (studio == null ? "" : " | " + studio.getNamaStudio())
                + " | " + Format.rupiah(hargaTiket);
    }
}
