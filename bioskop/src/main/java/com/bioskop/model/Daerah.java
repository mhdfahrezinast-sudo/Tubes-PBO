package com.bioskop.model;

import java.util.ArrayList;
import java.util.List;

public class Daerah {
    private int idDaerah;
    private String namaDaerah;
    private List<CabangBioskop> cabang = new ArrayList<>();

    public Daerah() {}
    public Daerah(int idDaerah, String namaDaerah) { this.idDaerah = idDaerah; this.namaDaerah = namaDaerah; }

    public List<CabangBioskop> getDaftarCabang() { return cabang; }
    public void setCabang(List<CabangBioskop> cabang) { this.cabang = cabang; }
    public int getIdDaerah() { return idDaerah; }
    public void setIdDaerah(int idDaerah) { this.idDaerah = idDaerah; }
    public String getNamaDaerah() { return namaDaerah; }
    public void setNamaDaerah(String namaDaerah) { this.namaDaerah = namaDaerah; }

    @Override public String toString() { return namaDaerah; }
}
