package com.bioskop.model;

import com.bioskop.service.TiketService;
import com.bioskop.service.TiketPrinter;
import com.bioskop.enums.StatusCetak;

public class Tiket {
    private int idTiket;
    private int idPemesanan;
    private String kodeTiket;
    private StatusCetak statusCetak = StatusCetak.BELUM_DICETAK;
    private Kursi kursi;
    private JadwalTayang jadwalTayang;

    public Tiket() {}

    public Film getFilm() { return jadwalTayang == null ? null : jadwalTayang.getFilm(); }
    public Studio getStudio() { return jadwalTayang == null ? null : jadwalTayang.getStudio(); }

    public int getIdTiket() { return idTiket; }
    public void setIdTiket(int idTiket) { this.idTiket = idTiket; }
    public int getIdPemesanan() { return idPemesanan; }
    public void setIdPemesanan(int idPemesanan) { this.idPemesanan = idPemesanan; }
    public String getKodeTiket() { return kodeTiket; }
    public void setKodeTiket(String kodeTiket) { this.kodeTiket = kodeTiket; }
    public StatusCetak getStatusCetak() { return statusCetak; }
    public void setStatusCetak(StatusCetak statusCetak) { this.statusCetak = statusCetak; }
    public Kursi getKursi() { return kursi; }
    public void setKursi(Kursi kursi) { this.kursi = kursi; }
    public JadwalTayang getJadwalTayang() { return jadwalTayang; }
    public void setJadwalTayang(JadwalTayang jadwalTayang) { this.jadwalTayang = jadwalTayang; }

    public void cetakETiket() { new TiketService().cetakTiket(idTiket, TiketPrinter.JENIS_ETIKET, null); }
    public void cetakFisik() { new TiketService().cetakTiket(idTiket, TiketPrinter.JENIS_FISIK, null); }
}
