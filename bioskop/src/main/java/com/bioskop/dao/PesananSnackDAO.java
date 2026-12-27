package com.bioskop.dao;

import com.bioskop.enums.StatusSnack;
import com.bioskop.model.MenuSnack;
import com.bioskop.model.PesananSnack;
import com.bioskop.util.JdbcHelper;
import com.bioskop.util.JdbcHelper.RowMapper;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class PesananSnackDAO {
    private static final String SELECT =
            "SELECT sn.id_snack, sn.id_pemesanan, sn.id_detail_snack, sn.id_petugas, sn.jumlah, sn.subtotal, sn.status, " +
            "ds.nama_snack, ds.harga, ds.stok " +
            "FROM snack sn JOIN detail_snack ds ON ds.id_detail_snack = sn.id_detail_snack ";

    private static final RowMapper<PesananSnack> MAPPER = rs -> {
        PesananSnack p = new PesananSnack();
        p.setIdPesananSnack(rs.getInt("id_snack"));
        p.setIdPemesanan(rs.getInt("id_pemesanan"));
        p.setIdPetugas(JdbcHelper.getIntOrNull(rs, "id_petugas"));
        p.setJumlah(rs.getInt("jumlah"));
        p.setSubtotal(rs.getBigDecimal("subtotal"));
        p.setStatus(StatusSnack.valueOf(rs.getString("status")));
        MenuSnack m = new MenuSnack();
        m.setIdSnack(rs.getInt("id_detail_snack"));
        m.setNamaSnack(rs.getString("nama_snack"));
        m.setHarga(rs.getBigDecimal("harga"));
        m.setStok(rs.getInt("stok"));
        p.setMenu(m);
        return p;
    };

    public int insert(Connection c, int idPemesanan, int idMenu, int jumlah, BigDecimal subtotal) throws SQLException {
        return JdbcHelper.insert(c,
                "INSERT INTO snack (id_pemesanan, id_detail_snack, jumlah, subtotal, status) VALUES (?,?,?,?, 'DIPESAN')",
                idPemesanan, idMenu, jumlah, subtotal);
    }

    public List<PesananSnack> findByPemesanan(Connection c, int idPemesanan) throws SQLException {
        return JdbcHelper.list(c, SELECT + "WHERE sn.id_pemesanan = ? ORDER BY sn.id_snack", MAPPER, idPemesanan);
    }

    public Optional<PesananSnack> findById(Connection c, int id) throws SQLException {
        return JdbcHelper.one(c, SELECT + "WHERE sn.id_snack = ?", MAPPER, id);
    }

    public Optional<PesananSnack> findByIdForUpdate(Connection c, int id) throws SQLException {
        if (!JdbcHelper.list(c, "SELECT id_snack FROM snack WHERE id_snack = ? FOR UPDATE",
                rs -> rs.getInt(1), id).isEmpty()) return findById(c, id);
        return Optional.empty();
    }

    /** Antrian dapur: snack yang belum SELESAI dan pemesanannya sudah LUNAS. */
    public List<PesananSnack> findAntrian(Connection c) throws SQLException {
        return JdbcHelper.list(c,
                SELECT + "JOIN pemesanan p ON p.id_pemesanan = sn.id_pemesanan " +
                "WHERE sn.status <> 'SELESAI' AND p.status_bayar = 'LUNAS' ORDER BY p.tanggal_pesan, sn.id_snack", MAPPER);
    }

    public int updateStatus(Connection c, int id, StatusSnack status, int idPetugas) throws SQLException {
        return JdbcHelper.update(c, "UPDATE snack SET status = ?, id_petugas = ? WHERE id_snack = ?", status, idPetugas, id);
    }
}
