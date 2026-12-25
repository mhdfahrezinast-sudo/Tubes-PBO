package com.bioskop.service;

import com.bioskop.config.Database;
import com.bioskop.dao.PemesananDAO;
import com.bioskop.dao.TiketDAO;
import com.bioskop.enums.StatusBayar;
import com.bioskop.enums.StatusCetak;
import com.bioskop.model.Pemesanan;
import com.bioskop.model.Tiket;
import com.bioskop.util.AppException;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Use case: Mencetak E-Tiket (pelanggan) dan Mencetak Tiket Fisik (kasir). Hanya untuk pemesanan LUNAS. */
public class TiketService {
    private final TiketDAO tiketDAO = new TiketDAO();
    private final PemesananDAO pemesananDAO = new PemesananDAO();

    /** @param idPelangganPemilik wajib diisi bila pemanggilnya pelanggan (untuk cek kepemilikan); null untuk kasir. */
    public List<String> cetakPemesanan(int idPemesanan, String jenis, Integer idPelangganPemilik) {
        return Database.tx(c -> {
            Pemesanan p = ambilPemesananLunas(c, idPemesanan, idPelangganPemilik);
            List<String> hasil = new ArrayList<>();
            for (Tiket t : tiketDAO.findByPemesanan(c, idPemesanan)) hasil.add(cetak(c, t, p, jenis));
            return hasil;
        });
    }

    public String cetakTiket(int idTiket, String jenis, Integer idPelangganPemilik) {
        return Database.tx(c -> {
            Tiket t = tiketDAO.findById(c, idTiket).orElseThrow(() -> new AppException("Tiket tidak ditemukan."));
            Pemesanan p = ambilPemesananLunas(c, t.getIdPemesanan(), idPelangganPemilik);
            return cetak(c, t, p, jenis);
        });
    }

    /** Kasir mencari tiket berdasarkan kode (mis. dari layar/QR pelanggan). */
    public String cetakTiketByKode(String kode, String jenis, Integer idPelangganPemilik) {
        return Database.tx(c -> {
            Tiket t = tiketDAO.findByKode(c, kode == null ? "" : kode.trim().toUpperCase())
                    .orElseThrow(() -> new AppException("Kode tiket tidak ditemukan."));
            Pemesanan p = ambilPemesananLunas(c, t.getIdPemesanan(), idPelangganPemilik);
            return cetak(c, t, p, jenis);
        });
    }

    private Pemesanan ambilPemesananLunas(Connection c, int idPemesanan, Integer idPelangganPemilik) throws SQLException {
        Pemesanan p = pemesananDAO.findById(c, idPemesanan)
                .orElseThrow(() -> new AppException("Pemesanan tidak ditemukan."));
        if (idPelangganPemilik != null && p.getIdPelanggan() != idPelangganPemilik)
            throw new AppException("Pemesanan ini bukan milik Anda.");
        if (p.getStatusBayar() != StatusBayar.LUNAS)
            throw new AppException("Tiket hanya dapat dicetak setelah pembayaran LUNAS (status sekarang: "
                    + p.getStatusBayar() + ").");
        return p;
    }

    private String cetak(Connection c, Tiket t, Pemesanan p, String jenis) throws SQLException {
        String teks = TiketPrinter.format(t, p, jenis);
        TiketPrinter.simpan(teks, t, jenis);
        if (t.getStatusCetak() != StatusCetak.SUDAH_DICETAK)
            tiketDAO.updateStatusCetak(c, t.getIdTiket(), StatusCetak.SUDAH_DICETAK);
        return teks;
    }
}
