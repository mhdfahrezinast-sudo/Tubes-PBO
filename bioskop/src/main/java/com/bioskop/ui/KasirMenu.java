package com.bioskop.ui;

import com.bioskop.model.DashboardKasir;
import com.bioskop.model.Kasir;
import com.bioskop.model.Pemesanan;
import com.bioskop.service.KasirService;
import com.bioskop.service.KatalogService;

class KasirMenu implements DashboardKasir {
    private final Input in;
    private final KasirService svc;
    private final KatalogService katalog = new KatalogService();
    private final Kasir user;

    KasirMenu(Input in, Kasir user) { this.in = in; this.user = user; this.svc = new KasirService(user); }

    public void tampilkan() {
        while (true) {
            System.out.println("\n===== DASHBOARD KASIR: " + user.getNama() + " =====");
            System.out.println("1. Layani pemesanan offline\n2. Verifikasi pembayaran / terima tunai\n3. Cetak tiket fisik\n0. Logout");
            switch (in.text("Pilih")) {
                case "1": in.aman(user::layaniPemesananOffline); break;
                case "2": in.aman(this::verifikasi); break;
                case "3": in.aman(this::cetakFisik); break;
                case "0": return;
                default: System.out.println("  ! Pilihan tidak valid.");
            }
        }
    }

    @Override public Pemesanan pemesananOffline() {
        PemesananWizard.Pilihan p = PemesananWizard.pilihJadwalDanKursi(in, katalog);
        if (p == null) return null;
        Integer idPelanggan = null;   // null = pembeli tanpa akun
        String s = in.text("ID pelanggan terdaftar (kosong = pembeli tanpa akun)");
        if (!s.isEmpty()) idPelanggan = Integer.parseInt(s.trim());
        Pemesanan pesanan = svc.layaniPemesananOffline(idPelanggan, p.jadwal.getIdJadwal(), p.idKursi);
        System.out.println("Pemesanan #" + pesanan.getIdPemesanan() + " dibuat.");
        PemesananWizard.tambahSnack(in, katalog, (idMenu, jml) -> svc.tambahSnack(pesanan.getIdPemesanan(), idMenu, jml));
        Tampil.pemesananDetail(svc.daftarMenungguPembayaran().stream()
                .filter(x -> x.getIdPemesanan() == pesanan.getIdPemesanan()).findFirst().orElseThrow());
        if (in.yesNo("Terima pembayaran tunai sekarang?")) {
            svc.terimaPembayaranTunai(pesanan.getIdPemesanan());
            System.out.println("  Pembayaran LUNAS.");
            if (in.yesNo("Cetak tiket fisik?")) PemesananWizard.cetak(svc.cetakTiketFisik(pesanan.getIdPemesanan()));
        } else if (in.yesNo("Batalkan pemesanan ini?")) {
            svc.batalkanPemesanan(pesanan.getIdPemesanan());
            System.out.println("  Pemesanan dibatalkan.");
        }
        return pesanan;
    }

    private void verifikasi() {
        Pemesanan p = in.pilih("Pemesanan menunggu pembayaran:", svc.daftarMenungguPembayaran(),
                x -> Tampil.pemesananRingkas(x) + " | " + x.getNamaPelanggan());
        if (p == null) return;
        Tampil.pemesananDetail(p);
        if (p.getMetodePembayaran() == null) {
            System.out.println("\n  1. Terima tunai (LUNAS)\n  2. Batalkan pemesanan\n  0. Kembali");
            switch (in.text("Pilih")) {
                case "1": svc.terimaPembayaranTunai(p.getIdPemesanan()); System.out.println("  Pembayaran LUNAS."); break;
                case "2": svc.batalkanPemesanan(p.getIdPemesanan()); System.out.println("  Dibatalkan."); break;
                default: break;
            }
        } else {
            System.out.println("\n  1. Terima pembayaran (LUNAS)\n  2. Tolak (BATAL)\n  0. Kembali");
            switch (in.text("Pilih")) {
                case "1": svc.verifikasiPembayaran(p.getIdPemesanan(), true); System.out.println("  Pembayaran diverifikasi: LUNAS."); break;
                case "2": svc.verifikasiPembayaran(p.getIdPemesanan(), false); System.out.println("  Pembayaran ditolak: BATAL."); break;
                default: break;
            }
        }
    }

    private void cetakFisik() {
        System.out.println("1. Berdasarkan nomor pemesanan\n2. Berdasarkan kode tiket");
        String pilih = in.text("Pilih");
        if (pilih.equals("1")) PemesananWizard.cetak(svc.cetakTiketFisik(in.integer("Nomor pemesanan")));
        else if (pilih.equals("2")) PemesananWizard.cetak(java.util.List.of(svc.cetakTiketFisikByKode(in.text("Kode tiket"))));
    }
}
