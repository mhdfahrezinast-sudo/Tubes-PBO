package com.bioskop.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Satu baris laporan penjualan per tanggal (hanya pemesanan LUNAS). */
public class LaporanHarian {
    private LocalDate tanggal;
    private int jumlahPemesanan;
    private int jumlahTiket;
    private BigDecimal pendapatanTiket = BigDecimal.ZERO;
    private BigDecimal pendapatanSnack = BigDecimal.ZERO;

    public BigDecimal getTotal() { return pendapatanTiket.add(pendapatanSnack); }

    public LocalDate getTanggal() { return tanggal; }
    public void setTanggal(LocalDate tanggal) { this.tanggal = tanggal; }
    public int getJumlahPemesanan() { return jumlahPemesanan; }
    public void setJumlahPemesanan(int jumlahPemesanan) { this.jumlahPemesanan = jumlahPemesanan; }
    public int getJumlahTiket() { return jumlahTiket; }
    public void setJumlahTiket(int jumlahTiket) { this.jumlahTiket = jumlahTiket; }
    public BigDecimal getPendapatanTiket() { return pendapatanTiket; }
    public void setPendapatanTiket(BigDecimal pendapatanTiket) { this.pendapatanTiket = pendapatanTiket; }
    public BigDecimal getPendapatanSnack() { return pendapatanSnack; }
    public void setPendapatanSnack(BigDecimal pendapatanSnack) { this.pendapatanSnack = pendapatanSnack; }
}
