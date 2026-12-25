package com.bioskop.model;

import com.bioskop.util.AppException;

import java.math.BigDecimal;

/** Menu snack. Tabel: detail_snack (pada class diagram: MenuSnack.idSnack = id_detail_snack). */
public class MenuSnack {
    private int idSnack;
    private String namaSnack;
    private BigDecimal harga;
    private int stok;

    public MenuSnack() {}

    /** Mengurangi stok di objek; mengembalikan sisa stok. (Pengurangan di database dilakukan atomik oleh DAO.) */
    public int kurangiStok(int jumlah) {
        if (jumlah > stok) throw new AppException("Stok " + namaSnack + " tidak cukup (sisa " + stok + ").");
        stok -= jumlah;
        return stok;
    }
    public void tambahStok(int jumlah) { stok += jumlah; }

    public int getIdSnack() { return idSnack; }
    public void setIdSnack(int idSnack) { this.idSnack = idSnack; }
    public String getNamaSnack() { return namaSnack; }
    public void setNamaSnack(String namaSnack) { this.namaSnack = namaSnack; }
    public BigDecimal getHarga() { return harga; }
    public void setHarga(BigDecimal harga) { this.harga = harga; }
    public int getStok() { return stok; }
    public void setStok(int stok) { this.stok = stok; }

    @Override public String toString() { return namaSnack; }
}
