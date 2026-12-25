package com.bioskop.service;

import com.bioskop.config.Database;
import com.bioskop.dao.*;
import com.bioskop.enums.Role;
import com.bioskop.model.Pelanggan;
import com.bioskop.model.User;
import com.bioskop.util.AppException;
import com.bioskop.util.PasswordUtil;
import com.bioskop.util.Validator;

import java.sql.Connection;
import java.sql.SQLException;

/** Use case: Login (semua aktor) dan Registrasi Akun (pelanggan). */
public class AuthService {
    private final AdministratorDAO adminDAO = new AdministratorDAO();
    private final KasirDAO kasirDAO = new KasirDAO();
    private final PetugasMakananDAO petugasDAO = new PetugasMakananDAO();
    private final PelangganDAO pelangganDAO = new PelangganDAO();

    /** @throws AppException bila email/password salah. Pesan sengaja tidak membedakan keduanya. */
    public User login(String email, String password, Role role) {
        String e = Validator.notBlank(email, "Email").toLowerCase();
        if (password == null || password.isEmpty()) throw new AppException("Password tidak boleh kosong.");
        if (role == null) throw new AppException("Pilih peran (role) terlebih dahulu.");

        User user = Database.read(c -> cari(c, role, e));
        if (user == null || !user.login(e, password)) throw new AppException("Email atau password salah.");
        SessionManager.set(user);
        return user;
    }

    public void logout() { SessionManager.clear(); }

    /** Registrasi akun pelanggan baru. */
    public Pelanggan registrasiAkun(String nama, String email, String noHp, String password) {
        String n = Validator.notBlank(nama, "Nama");
        String e = Validator.email(email);
        String hp = Validator.noHpOptional(noHp);
        Validator.password(password);

        return Database.tx(c -> {
            if (pelangganDAO.existsEmail(c, e)) throw new AppException("Email sudah terdaftar.");
            Pelanggan p = new Pelanggan(n, e, PasswordUtil.hash(password), hp);
            p.setIdPelanggan(pelangganDAO.insert(c, p));
            return p;
        });
    }

    private User cari(Connection c, Role role, String email) throws SQLException {
        switch (role) {
            case ADMINISTRATOR:   return adminDAO.findByEmail(c, email).orElse(null);
            case KASIR:           return kasirDAO.findByEmail(c, email).orElse(null);
            case PETUGAS_MAKANAN: return petugasDAO.findByEmail(c, email).orElse(null);
            case PELANGGAN:       return pelangganDAO.findByEmail(c, email).orElse(null);
            default:              return null;
        }
    }
}
