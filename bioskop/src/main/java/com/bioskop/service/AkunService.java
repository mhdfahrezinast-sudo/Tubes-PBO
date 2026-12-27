package com.bioskop.service;

import com.bioskop.config.Database;
import com.bioskop.enums.Role;
import com.bioskop.util.*;
import java.util.List;

/** CRUD akun keempat jenis user, serta pencarian dan profil pelanggan. */
public class AkunService {
    /** idCabang hanya terisi untuk kasir, noHp hanya untuk pelanggan. */
    public record Akun(int id, String nama, String email, String noHp, int idCabang) {}

    private static String tabel(Role r) {
        return switch (r) { case ADMINISTRATOR -> "administrator"; case KASIR -> "kasir";
            case PETUGAS_MAKANAN -> "petugas_makanan"; case PELANGGAN -> "pelanggan"; };
    }
    private static String kolomId(Role r) {
        return switch (r) { case ADMINISTRATOR -> "id_admin"; case KASIR -> "id_kasir";
            case PETUGAS_MAKANAN -> "id_petugas"; case PELANGGAN -> "id_pelanggan"; };
    }

    public List<Akun> daftar(Role r) {
        return Database.read(c -> JdbcHelper.list(c, "SELECT * FROM " + tabel(r) + " ORDER BY " + kolomId(r),
                rs -> new Akun(rs.getInt(kolomId(r)), rs.getString("nama"), rs.getString("email"),
                        r == Role.PELANGGAN ? rs.getString("no_hp") : null,
                        r == Role.KASIR ? rs.getInt("id_cabang") : 0)));
    }

    /** id 0 = akun baru. Password kosong saat mengubah berarti tidak diganti. */
    public void simpan(Role r, int id, String nama, String email, String password, String noHp, int idCabang) {
        cekWalkIn(r, id);
        String n = Validator.notBlank(nama, "Nama");
        String e = Validator.email(email);
        boolean gantiPassword = id == 0 || (password != null && !password.isEmpty());
        if (gantiPassword) Validator.password(password);
        String hp = r == Role.PELANGGAN ? Validator.noHpOptional(noHp) : null;
        Database.txRun(c -> {
            if (id == 0) {
                String hash = PasswordUtil.hash(password);
                if (r == Role.KASIR) JdbcHelper.insert(c, "INSERT INTO kasir (nama,email,password,id_cabang) VALUES (?,?,?,?)", n, e, hash, idCabang);
                else if (r == Role.PELANGGAN) JdbcHelper.insert(c, "INSERT INTO pelanggan (nama,email,password,no_hp) VALUES (?,?,?,?)", n, e, hash, hp);
                else JdbcHelper.insert(c, "INSERT INTO " + tabel(r) + " (nama,email,password) VALUES (?,?,?)", n, e, hash);
                return;
            }
            String where = " WHERE " + kolomId(r) + "=?";
            JdbcHelper.update(c, "UPDATE " + tabel(r) + " SET nama=?, email=?" + where, n, e, id);
            if (gantiPassword) JdbcHelper.update(c, "UPDATE " + tabel(r) + " SET password=?" + where, PasswordUtil.hash(password), id);
            if (r == Role.KASIR) JdbcHelper.update(c, "UPDATE kasir SET id_cabang=?" + where, idCabang, id);
            if (r == Role.PELANGGAN) JdbcHelper.update(c, "UPDATE pelanggan SET no_hp=?" + where, hp, id);
        });
    }

    public void hapus(Role r, int id) {
        cekWalkIn(r, id);
        var aktif = SessionManager.getCurrent();
        if (aktif != null && aktif.getRole() == r && aktif.getId() == id)
            throw new AppException("Akun yang sedang dipakai tidak bisa dihapus.");
        Database.txRun(c -> { JdbcHelper.update(c, "DELETE FROM " + tabel(r) + " WHERE " + kolomId(r) + "=?", id); });
    }

    /** @return id pelanggan dengan nomor HP tersebut; null (walk-in) bila nomor kosong. */
    public Integer cariIdByNoHp(String noHp) {
        if (noHp == null || noHp.isBlank()) return null;
        return daftar(Role.PELANGGAN).stream().filter(a -> noHp.trim().equals(a.noHp())).map(Akun::id).findFirst()
                .orElseThrow(() -> new AppException("Nomor HP belum terdaftar. Kosongkan untuk walk-in."));
    }

    private void cekWalkIn(Role r, int id) {
        if (r == Role.PELANGGAN && id == PemesananService.ID_PELANGGAN_OFFLINE)
            throw new AppException("Akun walk-in milik sistem, tidak boleh diubah.");
    }
}
