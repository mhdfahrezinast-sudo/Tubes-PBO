package com.bioskop.model;

/** Jumlah tiket terjual per film pada periode laporan. */
public class LaporanFilm {
    private final String judul;
    private final int jumlahTiket;

    public LaporanFilm(String judul, int jumlahTiket) { this.judul = judul; this.jumlahTiket = jumlahTiket; }
    public String getJudul() { return judul; }
    public int getJumlahTiket() { return jumlahTiket; }
}
