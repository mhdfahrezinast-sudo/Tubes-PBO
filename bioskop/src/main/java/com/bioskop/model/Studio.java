package com.bioskop.model;

import java.util.ArrayList;
import java.util.List;

public class Studio {
    private int idStudio;
    private int idCabang;
    private String namaStudio;
    private int kapasitasKursi;          // dihitung dari jumlah kursi (tidak disimpan di tabel)
    private CabangBioskop cabang;        // terisi pada query yang melakukan join
    private List<Kursi> kursi = new ArrayList<>();

    public Studio() {}

    public List<Kursi> getDaftarKursi() { return kursi; }
    public void setKursi(List<Kursi> kursi) { this.kursi = kursi; }
    public void tambahKursi(Kursi k) { kursi.add(k); kapasitasKursi = kursi.size(); }
    public int getIdStudio() { return idStudio; }
    public void setIdStudio(int idStudio) { this.idStudio = idStudio; }
    public int getIdCabang() { return idCabang; }
    public void setIdCabang(int idCabang) { this.idCabang = idCabang; }
    public String getNamaStudio() { return namaStudio; }
    public void setNamaStudio(String namaStudio) { this.namaStudio = namaStudio; }
    public int getKapasitasKursi() { return kapasitasKursi; }
    public void setKapasitasKursi(int kapasitasKursi) { this.kapasitasKursi = kapasitasKursi; }
    public CabangBioskop getCabang() { return cabang; }
    public void setCabang(CabangBioskop cabang) { this.cabang = cabang; }

    @Override public String toString() { return namaStudio; }
}
