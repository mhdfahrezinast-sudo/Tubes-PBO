package com.bioskop.dao;

import com.bioskop.enums.StatusBayar;
import com.bioskop.model.Pemesanan;
import com.bioskop.payment.MetodePembayaranFactory;
import com.bioskop.util.JdbcHelper;
import com.bioskop.util.JdbcHelper.RowMapper;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class PemesananDAO {
    private static final String SELECT =
            "SELECT p.*, pl.nama AS nama_pelanggan FROM pemesanan p " +
            "JOIN pelanggan pl ON pl.id_pelanggan = p.id_pelanggan ";

    private static final RowMapper<Pemesanan> MAPPER = rs -> {
        Pemesanan p = new Pemesanan();
        p.setIdPemesanan(rs.getInt("id_pemesanan"));
        p.setIdPelanggan(rs.getInt("id_pelanggan"));
        p.setNamaPelanggan(rs.getString("nama_pelanggan"));
        p.setIdKasir(JdbcHelper.getIntOrNull(rs, "id_kasir"));
        p.setTanggalPesan(JdbcHelper.getDateTime(rs, "tanggal_pesan"));
        p.setTotalBayar(rs.getBigDecimal("total_bayar"));
        p.setMetodePembayaran(MetodePembayaranFactory.dari(rs.getString("metode_bayar")));
        p.setStatusBayar(StatusBayar.valueOf(rs.getString("status_bayar")));
        return p;
    };

    public int insert(Connection c, int idPelanggan, Integer idKasir, LocalDateTime waktu, BigDecimal total) throws SQLException {
        return JdbcHelper.insert(c,
                "INSERT INTO pemesanan (id_pelanggan, id_kasir, tanggal_pesan, total_bayar, status_bayar) VALUES (?,?,?,?, 'PENDING')",
                idPelanggan, idKasir, waktu, total);
    }

    public Optional<Pemesanan> findById(Connection c, int id) throws SQLException {
        return JdbcHelper.one(c, SELECT + "WHERE p.id_pemesanan = ?", MAPPER, id);
    }

    /** Membaca sekaligus mengunci baris pemesanan sampai transaksi selesai. */
    public Optional<Pemesanan> findByIdForUpdate(Connection c, int id) throws SQLException {
        return JdbcHelper.one(c,
                "SELECT p.*, '' AS nama_pelanggan FROM pemesanan p WHERE p.id_pemesanan = ? FOR UPDATE", MAPPER, id);
    }

    public List<Pemesanan> findByPelanggan(Connection c, int idPelanggan) throws SQLException {
        return JdbcHelper.list(c, SELECT + "WHERE p.id_pelanggan = ? ORDER BY p.tanggal_pesan DESC, p.id_pemesanan DESC",
                MAPPER, idPelanggan);
    }

    public List<Pemesanan> findByStatus(Connection c, StatusBayar status) throws SQLException {
        return JdbcHelper.list(c, SELECT + "WHERE p.status_bayar = ? ORDER BY p.tanggal_pesan", MAPPER, status);
    }

    /** PENDING yang belum memilih metode bayar dan dibuat sebelum batas waktu. */
    public List<Integer> findIdKadaluarsa(Connection c, LocalDateTime batas) throws SQLException {
        return JdbcHelper.list(c,
                "SELECT id_pemesanan FROM pemesanan WHERE status_bayar = 'PENDING' AND metode_bayar IS NULL AND tanggal_pesan < ?",
                rs -> rs.getInt(1), batas);
    }

    public int updateMetode(Connection c, int id, String metode) throws SQLException {
        return JdbcHelper.update(c, "UPDATE pemesanan SET metode_bayar = ? WHERE id_pemesanan = ?", metode, id);
    }
    public int updateStatus(Connection c, int id, StatusBayar status) throws SQLException {
        return JdbcHelper.update(c, "UPDATE pemesanan SET status_bayar = ? WHERE id_pemesanan = ?", status, id);
    }
    public int updateKasir(Connection c, int id, int idKasir) throws SQLException {
        return JdbcHelper.update(c, "UPDATE pemesanan SET id_kasir = ? WHERE id_pemesanan = ?", idKasir, id);
    }
    public int tambahTotal(Connection c, int id, BigDecimal tambahan) throws SQLException {
        return JdbcHelper.update(c, "UPDATE pemesanan SET total_bayar = total_bayar + ? WHERE id_pemesanan = ?", tambahan, id);
    }
}
