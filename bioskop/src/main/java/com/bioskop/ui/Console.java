package com.bioskop.ui;

import com.bioskop.enums.Role;
import com.bioskop.model.*;
import com.bioskop.service.AuthService;

/** Menu utama console: login & registrasi, lalu mengarahkan ke dashboard sesuai peran. */
public class Console {
    private final Input in = new Input();
    private final AuthService auth = new AuthService();

    public void jalankan() {
        System.out.println("=======================================");
        System.out.println("   SISTEM PEMESANAN TIKET BIOSKOP");
        System.out.println("=======================================");
        while (true) {
            System.out.println("\n1. Login\n2. Registrasi akun pelanggan\n0. Keluar");
            switch (in.text("Pilih")) {
                case "1": in.aman(this::login); break;
                case "2": in.aman(this::registrasi); break;
                case "0": System.out.println("Terima kasih."); return;
                default: System.out.println("  ! Pilihan tidak valid.");
            }
        }
    }

    private void login() {
        Role role = in.pilih("Login sebagai:", java.util.List.of(Role.values()), Role::getLabel);
        if (role == null) return;
        String email = in.text("Email");
        User user = auth.login(email, in.password("Password"), role);
        System.out.println("\nSelamat datang, " + user.getNama() + "!");
        try {
            switch (user.getRole()) {
                case ADMINISTRATOR:   user.setDashboard(new AdminMenu(in, (Administrator) user)); break;
                case PELANGGAN:       user.setDashboard(new PelangganMenu(in, (Pelanggan) user)); break;
                case KASIR:           user.setDashboard(new KasirMenu(in, (Kasir) user)); break;
                case PETUGAS_MAKANAN: user.setDashboard(new PetugasMenu(in, (PetugasMakanan) user)); break;
                default: break;
            }
            user.tampilkanDashboard();
        } finally {
            user.logout();
            System.out.println("Anda telah logout.");
        }
    }

    private void registrasi() {
        String nama = in.text("Nama lengkap");
        String email = in.text("Email");
        String hp = in.text("No. HP (boleh kosong)");
        Pelanggan p = auth.registrasiAkun(nama, email, hp, in.password("Password (min. 6 karakter)"));
        System.out.println("  Registrasi berhasil. Silakan login, " + p.getNama() + ".");
    }
}
