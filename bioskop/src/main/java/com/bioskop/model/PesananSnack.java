package com.bioskop.model;

import com.bioskop.enums.StatusSnack;
import com.bioskop.util.AppException;

import java.math.BigDecimal;

/** Pesanan snack. Tabel: snack. */
public class PesananSnack {
    private int idPesananSnack;
    private int idPemesanan;
    private Integer idPetugas;
    private int jumlah;
    private BigDecimal subtotal;
    private StatusSnack status = StatusSnack.DIPESAN;
    private MenuSnack menu;

    public PesananSnack() {}

    public BigDecimal hitungSubtotal() { return menu.getHarga().multiply(BigDecimal.valueOf(jumlah)); }

    /** Status hanya boleh maju satu langkah: DIPESAN -> DIPROSES -> SELESAI. */
    public void ubahStatus(StatusSnack baru) {
        if (baru.ordinal() != status.ordinal() + 1)
            throw new AppException("Status snack tidak bisa diubah dari " + status + " ke " + baru + ".");
        status = baru;
    }

    public int getIdPesananSnack() { return idPesananSnack; }
    public void setIdPesananSnack(int idPesananSnack) { this.idPesananSnack = idPesananSnack; }
    public int getIdPemesanan() { return idPemesanan; }
    public void setIdPemesanan(int idPemesanan) { this.idPemesanan = idPemesanan; }
    public Integer getIdPetugas() { return idPetugas; }
    public void setIdPetugas(Integer idPetugas) { this.idPetugas = idPetugas; }
    public int getJumlah() { return jumlah; }
    public void setJumlah(int jumlah) { this.jumlah = jumlah; }
    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
    public StatusSnack getStatus() { return status; }
    public void setStatus(StatusSnack status) { this.status = status; }
    public MenuSnack getMenu() { return menu; }
    public void setMenu(MenuSnack menu) { this.menu = menu; }
}
