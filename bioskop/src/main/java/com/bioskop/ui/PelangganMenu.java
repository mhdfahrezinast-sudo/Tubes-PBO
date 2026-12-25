package com.bioskop.ui;

import com.bioskop.model.Dashboard;
import com.bioskop.model.Pelanggan;
import com.bioskop.model.Pemesanan;
import com.bioskop.enums.StatusBayar;
import com.bioskop.payment.MetodePembayaran;
import com.bioskop.service.KatalogService;
import com.bioskop.service.PelangganService;

import java.util.List;

class PelangganMenu implements Dashboard {
    private final Input in;
    private final PelangganService svc;
    private final KatalogService katalog = new KatalogService();
    private final Pelanggan user;

    PelangganMenu(Input in, Pelanggan user) { this.in = in; this.user = user; this.svc = new PelangganService(user); }

    public void tampilkan() {
        while (true) {
            System.out.println("\n===== DASHBOARD PELANGGAN: " + user.getNama() + " =====");
            System.out.println("1. Pesan tiket\n2. Riwayat pesanan (bayar / snack / cetak e-tiket)\n0. Logout");
            switch (in.text("Pilih")) {
                case "1": in.aman(this::pesanTiket); break;
                case "2": in.aman(this::riwayat); break;
                case "0": return;
                default: System.out.println("  ! Pilihan tidak valid.");
            }
        }
    }

    private void pesanTiket() {
        PemesananWizard.Pilihan p = PemesananWizard.pilihJadwalDanKursi(in, katalog);
        if (p == null) return;
        Pemesanan pesanan = svc.pesanTiket(p.jadwal.getIdJadwal(), p.idKursi);
        System.out.println("\nPemesanan #" + pesanan.getIdPemesanan() + " dibuat (PENDING). Segera selesaikan pembayaran.");
        PemesananWizard.tambahSnack(in, katalog, (idMenu, jml) -> svc.beliSnack(pesanan.getIdPemesanan(), idMenu, jml));
        Pemesanan terbaru = lihat(pesanan.getIdPemesanan());
        Tampil.pemesananDetail(terbaru);
        if (in.yesNo("Bayar sekarang?")) bayar(terbaru.getIdPemesanan());
    }

    private Pemesanan lihat(int id) {
        return svc.lihatRiwayatPesanan().stream().filter(x -> x.getIdPemesanan() == id).findFirst().orElseThrow();
    }

    private void bayar(int idPemesanan) {
        MetodePembayaran m = PemesananWizard.pilihMetode(in, false);
        if (m == null) return;
        svc.bayarTiket(idPemesanan, m);
        System.out.println("  Pembayaran diajukan. Menunggu verifikasi kasir; setelah LUNAS e-tiket bisa dicetak.");
    }

    private void riwayat() {
        List<Pemesanan> list = svc.lihatRiwayatPesanan();
        Pemesanan p = in.pilih("Riwayat pesanan Anda:", list, Tampil::pemesananRingkas);
        if (p == null) return;
        Tampil.pemesananDetail(p);
        boolean pending = p.getStatusBayar() == StatusBayar.PENDING;
        boolean belumBayar = pending && p.getMetodePembayaran() == null;
        System.out.println("\nAksi:");
        if (belumBayar) System.out.println("  1. Bayar\n  2. Tambah snack\n  3. Batalkan pesanan");
        if (p.getStatusBayar() == StatusBayar.LUNAS) System.out.println("  4. Cetak e-tiket");
        System.out.println("  0. Kembali");
        switch (in.text("Pilih")) {
            case "1": if (belumBayar) bayar(p.getIdPemesanan()); break;
            case "2": if (belumBayar) PemesananWizard.tambahSnack(in, katalog, (idMenu, jml) -> svc.beliSnack(p.getIdPemesanan(), idMenu, jml)); break;
            case "3": if (belumBayar && in.yesNo("Yakin batalkan?")) { svc.batalkanPesanan(p.getIdPemesanan()); System.out.println("  Pesanan dibatalkan."); } break;
            case "4": if (p.getStatusBayar() == StatusBayar.LUNAS) PemesananWizard.cetak(svc.cetakETiket(p.getIdPemesanan())); break;
            default: break;
        }
    }
}
