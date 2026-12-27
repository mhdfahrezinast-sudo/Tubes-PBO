package com.bioskop.service;

import com.bioskop.config.Database;
import com.bioskop.dao.TiketDAO;
import com.bioskop.model.JadwalTayang;
import com.bioskop.util.AppException;

import com.bioskop.model.Kasir;
import com.bioskop.model.Pemesanan;
import com.bioskop.model.PesananSnack;
import com.bioskop.model.Tiket;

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
        cekCabang(new KatalogService().getJadwalById(idJadwal));
        return pemesananService.buatPemesanan(pemilik, kasir.getIdKasir(), idJadwal, idKursi);
    }

    public PesananSnack tambahSnack(int idPemesanan, int idMenu, int jumlah) {
        cekPemesanan(idPemesanan);
        return pemesananService.tambahSnack(idPemesanan, idMenu, jumlah, null);
    }

    /** Pembeli membayar tunai di loket -> langsung LUNAS. */
    public Pemesanan terimaPembayaranTunai(int idPemesanan) {
        cekPemesanan(idPemesanan);
        return pemesananService.terimaPembayaranTunai(idPemesanan, kasir.getIdKasir());
    }

    /** Memverifikasi pembayaran yang diajukan pelanggan secara online: terima = LUNAS, tolak = BATAL. */
    public Pemesanan verifikasiPembayaran(int idPemesanan, boolean terima) {
        cekPemesanan(idPemesanan);
        return pemesananService.verifikasiPembayaran(idPemesanan, kasir.getIdKasir(), terima);
    }

    public Pemesanan batalkanPemesanan(int idPemesanan) {
        cekPemesanan(idPemesanan);
        return pemesananService.batalkanPemesanan(idPemesanan, null);
    }

    public List<Pemesanan> daftarMenungguPembayaran() { 
        return pemesananService.getMenungguPembayaran().stream().filter(this::milikCabang).collect(java.util.stream.Collectors.toList());
    }

    /** Daftar tiket LUNAS di cabang kasir ini (untuk dicek / dicetak ulang). */
    public List<Tiket> daftarTiketCabang() {
        return Database.read(c -> new TiketDAO().findByCabang(c, kasir.getIdCabang()));
    }

    public List<String> cetakTiketFisik(int idPemesanan) {
        cekPemesanan(idPemesanan);
        return tiketService.cetakPemesanan(idPemesanan, TiketPrinter.JENIS_FISIK, null);
    }

    public String cetakTiketFisikByKode(String kodeTiket) {
        cekPemesanan(Database.read(c -> new TiketDAO().findByKode(c, kodeTiket == null ? "" : kodeTiket.trim().toUpperCase()))
                .orElseThrow(() -> new AppException("Kode tiket tidak ditemukan.")).getIdPemesanan());
        return tiketService.cetakTiketByKode(kodeTiket, TiketPrinter.JENIS_FISIK, null);
    }

    private boolean milikCabang(Pemesanan p) {
        return p.getTiket().stream().allMatch(t -> t.getJadwalTayang().getStudio().getCabang().getIdCabang() == kasir.getIdCabang());
    }

    private void cekPemesanan(int idPemesanan) {
        if (!milikCabang(pemesananService.getPemesanan(idPemesanan)))
            throw new AppException("Pemesanan ini milik cabang lain.");
    }

    private void cekCabang(JadwalTayang j) {
        if (j.getStudio().getCabang().getIdCabang() != kasir.getIdCabang())
            throw new AppException("Jadwal ini milik cabang lain.");
    }

    public Kasir getKasir() { return kasir; }
}
