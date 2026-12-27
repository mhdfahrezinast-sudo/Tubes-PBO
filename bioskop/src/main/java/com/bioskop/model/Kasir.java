package com.bioskop.model;

import com.bioskop.enums.StatusBayar;
import com.bioskop.service.KasirService;
import com.bioskop.enums.Role;

public class Kasir extends User {
    private int idKasir;
    private int idCabang;

    public int getIdCabang() { return idCabang; }
    public void setIdCabang(int idCabang) { this.idCabang = idCabang; }

    public Kasir() {}
    public Kasir(String nama, String email, String password) { super(nama, email, password); }

    public int getIdKasir() { return idKasir; }
    public void setIdKasir(int idKasir) { this.idKasir = idKasir; }
    @Override public int getId() { return idKasir; }
    @Override public Role getRole() { return Role.KASIR; }

    /** @return pemesanan yang dibuat, atau null bila dibatalkan sebelum dibuat. */
    public Pemesanan layaniPemesananOffline() { return ((DashboardKasir) dashboard).pemesananOffline(); }

    public boolean verifikasiPembayaran(Pemesanan p) {
        return new KasirService(this).verifikasiPembayaran(p.getIdPemesanan(), true)
                .getStatusBayar() == StatusBayar.LUNAS;
    }

    public void cetakTiketFisik(Tiket t) { new KasirService(this).cetakTiketFisikByKode(t.getKodeTiket()); }
}
