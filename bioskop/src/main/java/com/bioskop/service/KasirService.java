package com.bioskop.service;

import com.bioskop.model.Kasir;
import com.bioskop.model.Pemesanan;
import com.bioskop.model.PesananSnack;

import java.util.Collection;
import java.util.List;

/** Aksi milik aktor Kasir: layani pesanan offline, verifikasi pembayaran, cetak tiket fisik. */
public class KasirService {
    private final Kasir kasir;
    private final PemesananService pemesananService = new PemesananService();
    private final TiketService tiketService = new TiketService();

    public KasirService(Kasir kasir) { this.kasir = kasir; }

    /**
     * Melayani pembeli di loket.
     * @param idPelanggan id pelanggan terdaftar, atau null untuk pembeli tanpa akun (walk-in).
     */
    public Pemesanan layaniPemesananOffline(Integer idPelanggan, int idJadwal, Collection<Integer> idKursi) {
        int pemilik = idPelanggan != null ? idPelanggan : PemesananService.ID_PELANGGAN_OFFLINE;
        return pemesananService.buatPemesanan(pemilik, kasir.getIdKasir(), idJadwal, idKursi);
    }

    public PesananSnack tambahSnack(int idPemesanan, int idMenu, int jumlah) {
        return pemesananService.tambahSnack(idPemesanan, idMenu, jumlah, null);
    }

    /** Pembeli membayar tunai di loket -> langsung LUNAS. */
    public Pemesanan terimaPembayaranTunai(int idPemesanan) {
        return pemesananService.terimaPembayaranTunai(idPemesanan, kasir.getIdKasir());
    }

    /** Memverifikasi pembayaran yang diajukan pelanggan secara online: terima = LUNAS, tolak = BATAL. */
    public Pemesanan verifikasiPembayaran(int idPemesanan, boolean terima) {
        return pemesananService.verifikasiPembayaran(idPemesanan, kasir.getIdKasir(), terima);
    }

    public Pemesanan batalkanPemesanan(int idPemesanan) {
        return pemesananService.batalkanPemesanan(idPemesanan, null);
    }

    public List<Pemesanan> daftarMenungguPembayaran() { return pemesananService.getMenungguPembayaran(); }

    public List<String> cetakTiketFisik(int idPemesanan) {
        return tiketService.cetakPemesanan(idPemesanan, TiketPrinter.JENIS_FISIK, null);
    }

    public String cetakTiketFisikByKode(String kodeTiket) {
        return tiketService.cetakTiketByKode(kodeTiket, TiketPrinter.JENIS_FISIK, null);
    }

    public Kasir getKasir() { return kasir; }
}
