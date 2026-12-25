package com.bioskop.model;

import com.bioskop.service.KatalogService;
public class Kursi {
    private int idKursi;
    private int idStudio;
    private char baris;
    private int nomor;

    public Kursi() {}
    public Kursi(int idKursi, int idStudio, char baris, int nomor) {
        this.idKursi = idKursi; this.idStudio = idStudio; this.baris = baris; this.nomor = nomor;
    }

    /** Kode kursi yang dibaca pengguna, mis. "A7". */
    public String getKode() { return "" + baris + nomor; }

    public int getIdKursi() { return idKursi; }
    public void setIdKursi(int idKursi) { this.idKursi = idKursi; }
    public int getIdStudio() { return idStudio; }
    public void setIdStudio(int idStudio) { this.idStudio = idStudio; }
    public char getBaris() { return baris; }
    public void setBaris(char baris) { this.baris = baris; }
    public int getNomor() { return nomor; }
    public void setNomor(int nomor) { this.nomor = nomor; }

    @Override public String toString() { return getKode(); }

    public boolean cekTersedia(JadwalTayang j) { return new KatalogService().cekTersedia(idKursi, j.getIdJadwal()); }
}
