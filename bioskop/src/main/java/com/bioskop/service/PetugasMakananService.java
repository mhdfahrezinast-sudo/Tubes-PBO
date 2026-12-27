package com.bioskop.service;

import com.bioskop.config.Database;
import com.bioskop.dao.MenuSnackDAO;
import com.bioskop.dao.PesananSnackDAO;
import com.bioskop.enums.StatusBayar;
import com.bioskop.enums.StatusSnack;
import com.bioskop.model.MenuSnack;
import com.bioskop.model.PesananSnack;
import com.bioskop.model.PetugasMakanan;
import com.bioskop.util.AppException;
import com.bioskop.util.Validator;

import java.math.BigDecimal;
import java.util.List;

/** Aksi milik aktor Petugas Makanan: proses pesanan snack & kelola menu snack. */
public class PetugasMakananService {
    private final PetugasMakanan petugas;
    private final MenuSnackDAO menuDAO = new MenuSnackDAO();
    private final PesananSnackDAO snackDAO = new PesananSnackDAO();

    public PetugasMakananService(PetugasMakanan petugas) { this.petugas = petugas; }

    // ---- Memproses Pesanan Snack ----

    /** Antrian snack yang pemesanannya sudah LUNAS dan belum SELESAI. */
    public List<PesananSnack> daftarAntrianSnack() { return Database.read(snackDAO::findAntrian); }

    /** Memajukan status satu langkah: DIPESAN -> DIPROSES -> SELESAI. @return pesanan setelah diperbarui. */
    public PesananSnack prosesPesananSnack(int idPesananSnack) {
        return Database.tx(c -> {
            PesananSnack s = snackDAO.findByIdForUpdate(c, idPesananSnack)
                    .orElseThrow(() -> new AppException("Pesanan snack tidak ditemukan."));
            // hanya pesanan yang sudah dibayar yang boleh diproses
            boolean lunas = snackDAO.findAntrian(c).stream().anyMatch(a -> a.getIdPesananSnack() == idPesananSnack);
            if (!lunas && s.getStatus() != StatusSnack.SELESAI)
                throw new AppException("Pesanan snack ini belum dibayar (pemesanan belum " + StatusBayar.LUNAS + ").");
            if (s.getStatus() == StatusSnack.SELESAI) throw new AppException("Pesanan snack sudah SELESAI.");

            s.ubahStatus(StatusSnack.values()[s.getStatus().ordinal() + 1]);
            snackDAO.updateStatus(c, idPesananSnack, s.getStatus(), petugas.getIdPetugas());
            s.setIdPetugas(petugas.getIdPetugas());
            return s;
        });
    }

    // ---- Mengelola Menu Snack ----

    public List<MenuSnack> daftarMenu() { return Database.read(menuDAO::findAll); }

    public int tambahMenu(String nama, BigDecimal harga, int stok) {
        String n = Validator.notBlank(nama, "Nama snack");
        Validator.positive(harga, "Harga");
        if (stok < 0) throw new AppException("Stok tidak boleh negatif.");
        return Database.tx(c -> menuDAO.insert(c, n, harga, stok));
    }

    public void ubahMenu(int idMenu, String nama, BigDecimal harga, int stok) {
        String n = Validator.notBlank(nama, "Nama snack");
        Validator.positive(harga, "Harga");
        if (stok < 0) throw new AppException("Stok tidak boleh negatif.");
        Database.txRun(c -> {
            if (menuDAO.update(c, idMenu, n, harga, stok) == 0 && menuDAO.findById(c, idMenu).isEmpty())
                throw new AppException("Menu snack tidak ditemukan.");
        });
    }

    public void hapusMenu(int idMenu) {
        Database.txRun(c -> {
            if (menuDAO.delete(c, idMenu) == 0) throw new AppException("Menu snack tidak ditemukan.");
        });
    }

    public PetugasMakanan getPetugas() { return petugas; }
}
