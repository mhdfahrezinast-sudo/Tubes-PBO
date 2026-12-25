package com.bioskop.model;

import com.bioskop.enums.StatusBayar;
import com.bioskop.payment.MetodePembayaran;
import com.bioskop.util.AppException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Pemesanan {
    private int idPemesanan;
    private int idPelanggan;
    private String namaPelanggan;     // terisi oleh query yang melakukan join
    private Integer idKasir;
    private LocalDateTime tanggalPesan;
    private BigDecimal totalBayar = BigDecimal.ZERO;
    private StatusBayar statusBayar = StatusBayar.PENDING;
    private MetodePembayaran metodePembayaran;
    private List<Tiket> tiket = new ArrayList<>();
    private List<PesananSnack> pesananSnack = new ArrayList<>();

    public Pemesanan() {}

    /** Total = harga tiap tiket (sesuai jadwalnya) + subtotal semua snack. */
    public BigDecimal hitungTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (Tiket t : tiket) total = total.add(t.getJadwalTayang().getHargaTiket());
        for (PesananSnack s : pesananSnack) total = total.add(s.getSubtotal());
        return total;
    }

    /** Menjalankan metode pembayaran terpilih. Status LUNAS baru ditetapkan setelah diverifikasi kasir. */
    public boolean bayar() {
        if (metodePembayaran == null) throw new AppException("Metode pembayaran belum dipilih.");
        return metodePembayaran.prosesBayar(totalBayar);
    }

    public int getIdPemesanan() { return idPemesanan; }
    public void setIdPemesanan(int idPemesanan) { this.idPemesanan = idPemesanan; }
    public int getIdPelanggan() { return idPelanggan; }
    public void setIdPelanggan(int idPelanggan) { this.idPelanggan = idPelanggan; }
    public String getNamaPelanggan() { return namaPelanggan; }
    public void setNamaPelanggan(String namaPelanggan) { this.namaPelanggan = namaPelanggan; }
    public Integer getIdKasir() { return idKasir; }
    public void setIdKasir(Integer idKasir) { this.idKasir = idKasir; }
    public LocalDateTime getTanggalPesan() { return tanggalPesan; }
    public void setTanggalPesan(LocalDateTime tanggalPesan) { this.tanggalPesan = tanggalPesan; }
    public BigDecimal getTotalBayar() { return totalBayar; }
    public void setTotalBayar(BigDecimal totalBayar) { this.totalBayar = totalBayar; }
    public StatusBayar getStatusBayar() { return statusBayar; }
    public void setStatusBayar(StatusBayar statusBayar) { this.statusBayar = statusBayar; }
    public MetodePembayaran getMetodePembayaran() { return metodePembayaran; }
    public void setMetodePembayaran(MetodePembayaran metodePembayaran) { this.metodePembayaran = metodePembayaran; }
    public List<Tiket> getTiket() { return tiket; }
    public void setTiket(List<Tiket> tiket) { this.tiket = tiket; }
    public List<PesananSnack> getPesananSnack() { return pesananSnack; }
    public void setPesananSnack(List<PesananSnack> pesananSnack) { this.pesananSnack = pesananSnack; }
}
