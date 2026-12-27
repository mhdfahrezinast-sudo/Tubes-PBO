package com.bioskop.service;

import com.bioskop.config.Database;
import com.bioskop.util.*;
import java.util.List;

/** Administrator: lihat, batalkan, dan hapus transaksi. */
public class TransaksiService {
    public record Baris(int id, String waktu, String pelanggan, String total, String status) {}

    public List<Baris> daftar() {
        return Database.read(c -> JdbcHelper.list(c,
                "SELECT p.*, u.nama FROM pemesanan p JOIN pelanggan u ON u.id_pelanggan = p.id_pelanggan ORDER BY p.id_pemesanan DESC",
                rs -> new Baris(rs.getInt("id_pemesanan"), rs.getString("tanggal_pesan"), rs.getString("nama"),
                        Format.rupiah(rs.getBigDecimal("total_bayar")), rs.getString("status_bayar"))));
    }

    public void batalkan(int id) { new PemesananService().batalkanPemesanan(id, null); }

    /** Hanya pesanan BATAL, supaya laporan penjualan tidak berubah. */
    public void hapus(int id) {
        Database.txRun(c -> {
            if (JdbcHelper.count(c, "SELECT COUNT(*) FROM pemesanan WHERE id_pemesanan=? AND status_bayar='BATAL'", id) == 0)
                throw new AppException("Hanya pesanan BATAL yang bisa dihapus.");
            JdbcHelper.update(c, "DELETE FROM snack WHERE id_pemesanan=?", id);
            JdbcHelper.update(c, "DELETE FROM tiket WHERE id_pemesanan=?", id);
            JdbcHelper.update(c, "DELETE FROM pemesanan WHERE id_pemesanan=?", id);
        });
    }
}
