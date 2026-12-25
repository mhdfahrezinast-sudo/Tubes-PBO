package com.bioskop.ui;

import com.bioskop.model.DashboardPetugas;
import com.bioskop.model.MenuSnack;
import com.bioskop.model.PesananSnack;
import com.bioskop.model.PetugasMakanan;
import com.bioskop.service.PetugasMakananService;
import com.bioskop.util.Format;

class PetugasMenu implements DashboardPetugas {
    private final Input in;
    private final PetugasMakananService svc;
    private final PetugasMakanan user;

    PetugasMenu(Input in, PetugasMakanan user) { this.in = in; this.user = user; this.svc = new PetugasMakananService(user); }

    public void tampilkan() {
        while (true) {
            System.out.println("\n===== DASHBOARD PETUGAS MAKANAN: " + user.getNama() + " =====");
            System.out.println("1. Proses pesanan snack\n2. Kelola menu snack\n0. Logout");
            switch (in.text("Pilih")) {
                case "1": in.aman(this::proses); break;
                case "2": in.aman(user::kelolaMenuSnack); break;
                case "0": return;
                default: System.out.println("  ! Pilihan tidak valid.");
            }
        }
    }

    private void proses() {
        PesananSnack s = in.pilih("Antrian snack (pemesanan sudah LUNAS):", svc.daftarAntrianSnack(),
                x -> String.format("#%d | pemesanan #%d | %s x%d | %s", x.getIdPesananSnack(), x.getIdPemesanan(),
                        x.getMenu().getNamaSnack(), x.getJumlah(), x.getStatus()));
        if (s == null) return;
        user.prosesPesananSnack(s);
        System.out.println("  Status snack #" + s.getIdPesananSnack() + " sekarang: " + s.getStatus());
    }

    @Override public void menuSnack() {
        while (true) {
            System.out.println("\n-- Menu snack --");
            svc.daftarMenu().forEach(m -> System.out.printf("  #%d %-20s %-10s stok %d%n", m.getIdSnack(), m.getNamaSnack(), Format.rupiah(m.getHarga()), m.getStok()));
            System.out.println("1. Tambah  2. Ubah  3. Hapus  0. Kembali");
            switch (in.text("Pilih")) {
                case "1": in.aman(() -> { String n = in.text("Nama"); svc.tambahMenu(n, in.decimal("Harga"), in.integer("Stok")); System.out.println("  Menu ditambahkan."); }); break;
                case "2": in.aman(() -> {
                    MenuSnack m = in.pilih("Ubah menu:", svc.daftarMenu(), MenuSnack::getNamaSnack);
                    if (m == null) return;
                    String n = in.text("Nama [" + m.getNamaSnack() + "]"); if (n.isEmpty()) n = m.getNamaSnack();
                    svc.ubahMenu(m.getIdSnack(), n, in.decimal("Harga"), in.integer("Stok"));
                    System.out.println("  Menu diubah."); }); break;
                case "3": in.aman(() -> {
                    MenuSnack m = in.pilih("Hapus menu:", svc.daftarMenu(), MenuSnack::getNamaSnack);
                    if (m != null && in.yesNo("Hapus " + m.getNamaSnack() + "?")) { svc.hapusMenu(m.getIdSnack()); System.out.println("  Dihapus."); } }); break;
                case "0": return;
                default: System.out.println("  ! Pilihan tidak valid.");
            }
        }
    }
}
