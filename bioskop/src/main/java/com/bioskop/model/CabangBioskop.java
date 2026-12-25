package com.bioskop.model;

import java.util.ArrayList;
import java.util.List;

public class CabangBioskop {
    private int idCabang;
    private int idDaerah;
    private int idAdmin;
    private String namaCabang;
    private String alamat;
    private List<Studio> studio = new ArrayList<>();

    public CabangBioskop() {}

    public List<Studio> getDaftarStudio() { return studio; }
    public void setStudio(List<Studio> studio) { this.studio = studio; }
    public int getIdCabang() { return idCabang; }
    public void setIdCabang(int idCabang) { this.idCabang = idCabang; }
    public int getIdDaerah() { return idDaerah; }
    public void setIdDaerah(int idDaerah) { this.idDaerah = idDaerah; }
    public int getIdAdmin() { return idAdmin; }
    public void setIdAdmin(int idAdmin) { this.idAdmin = idAdmin; }
    public String getNamaCabang() { return namaCabang; }
    public void setNamaCabang(String namaCabang) { this.namaCabang = namaCabang; }
    public String getAlamat() { return alamat; }
    public void setAlamat(String alamat) { this.alamat = alamat; }

    @Override public String toString() { return namaCabang; }
}
