package com.bioskop.service;

import com.bioskop.model.Pelanggan;
import com.bioskop.model.Pemesanan;
import com.bioskop.model.PesananSnack;
import com.bioskop.payment.MetodePembayaran;

import java.util.Collection;
import java.util.List;

/**
 * Aksi milik aktor Pelanggan (pesanTiket, beliSnack, lihatRiwayatPesanan, cetakETiket ...).
 * Memilih daerah/cabang/film/jadwal/kursi memakai {@link KatalogService}. Registrasi ada di {@link AuthService}.
 */
public class PelangganService {
    private final Pelanggan pelanggan;
    private final PemesananService pemesananService = new PemesananService();
    private final TiketService tiketService = new TiketService();

    public PelangganService(Pelanggan pelanggan) { this.pelanggan = pelanggan; }

    public Pemesanan pesanTiket(int idJadwal, Collection<Integer> idKursi) {
        return pemesananService.buatPemesanan(pelanggan.getIdPelanggan(), null, idJadwal, idKursi);
    }

    public PesananSnack beliSnack(int idPemesanan, int idMenu, int jumlah) {
        return pemesananService.tambahSnack(idPemesanan, idMenu, jumlah, pelanggan.getIdPelanggan());
    }

    /** Mengajukan pembayaran. Pesanan menjadi LUNAS setelah kasir memverifikasi. */
    public Pemesanan bayarTiket(int idPemesanan, MetodePembayaran metode) {
        return pemesananService.ajukanPembayaran(idPemesanan, pelanggan.getIdPelanggan(), metode);
    }

    public Pemesanan batalkanPesanan(int idPemesanan) {
        return pemesananService.batalkanPemesanan(idPemesanan, pelanggan.getIdPelanggan());
    }

    public List<Pemesanan> lihatRiwayatPesanan() {
        List<Pemesanan> riwayat = pemesananService.getRiwayat(pelanggan.getIdPelanggan());
        pelanggan.setDaftarPesanan(riwayat);
        return riwayat;
    }

    /** Mencetak seluruh e-tiket sebuah pemesanan LUNAS (teks tiket dikembalikan & disimpan ke tiket-output/). */
    public List<String> cetakETiket(int idPemesanan) {
        return tiketService.cetakPemesanan(idPemesanan, TiketPrinter.JENIS_ETIKET, pelanggan.getIdPelanggan());
    }

    public Pelanggan getPelanggan() { return pelanggan; }
}
