package com.bioskop.model;

import java.util.ArrayList;
import java.util.List;

public class Film {
    private int idFilm;
    private int idAdmin;
    private String judul;
    private String genre;
    private int durasiMenit;
    private List<JadwalTayang> daftarJadwal = new ArrayList<>();

    public Film() {}

    public String getDetailFilm() { return judul + " (" + genre + ", " + durasiMenit + " menit)"; }

    public int getIdFilm() { return idFilm; }
    public void setIdFilm(int idFilm) { this.idFilm = idFilm; }
    public int getIdAdmin() { return idAdmin; }
    public void setIdAdmin(int idAdmin) { this.idAdmin = idAdmin; }
    public String getJudul() { return judul; }
    public void setJudul(String judul) { this.judul = judul; }
    public String getGenre() { return genre; }
    public void setGenre(String genre) { this.genre = genre; }
    public int getDurasiMenit() { return durasiMenit; }
    public void setDurasiMenit(int durasiMenit) { this.durasiMenit = durasiMenit; }
    public List<JadwalTayang> getDaftarJadwal() { return daftarJadwal; }
    public void setDaftarJadwal(List<JadwalTayang> daftarJadwal) { this.daftarJadwal = daftarJadwal; }

    @Override public String toString() { return judul; }
}
