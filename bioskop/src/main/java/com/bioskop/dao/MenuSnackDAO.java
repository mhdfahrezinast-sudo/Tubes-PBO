package com.bioskop.dao;

import com.bioskop.model.MenuSnack;
import com.bioskop.util.JdbcHelper;
import com.bioskop.util.JdbcHelper.RowMapper;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class MenuSnackDAO {
    static final RowMapper<MenuSnack> MAPPER = rs -> {
        MenuSnack m = new MenuSnack();
        m.setIdSnack(rs.getInt("id_detail_snack"));
        m.setNamaSnack(rs.getString("nama_snack"));
        m.setHarga(rs.getBigDecimal("harga"));
        m.setStok(rs.getInt("stok"));
        return m;
    };

    public List<MenuSnack> findAll(Connection c) throws SQLException {
        return JdbcHelper.list(c, "SELECT * FROM detail_snack ORDER BY nama_snack", MAPPER);
    }
    public Optional<MenuSnack> findById(Connection c, int id) throws SQLException {
        return JdbcHelper.one(c, "SELECT * FROM detail_snack WHERE id_detail_snack = ?", MAPPER, id);
    }
    public int insert(Connection c, String nama, BigDecimal harga, int stok) throws SQLException {
        return JdbcHelper.insert(c, "INSERT INTO detail_snack (nama_snack, harga, stok) VALUES (?,?,?)", nama, harga, stok);
    }
    public int update(Connection c, int id, String nama, BigDecimal harga, int stok) throws SQLException {
        return JdbcHelper.update(c, "UPDATE detail_snack SET nama_snack=?, harga=?, stok=? WHERE id_detail_snack=?",
                nama, harga, stok, id);
    }
    public int delete(Connection c, int id) throws SQLException {
        return JdbcHelper.update(c, "DELETE FROM detail_snack WHERE id_detail_snack = ?", id);
    }

    /** Pengurangan stok atomik: hanya berhasil bila stok masih cukup. @return true bila berhasil. */
    public boolean kurangiStok(Connection c, int id, int jumlah) throws SQLException {
        return JdbcHelper.update(c, "UPDATE detail_snack SET stok = stok - ? WHERE id_detail_snack = ? AND stok >= ?",
                jumlah, id, jumlah) > 0;
    }
    public int tambahStok(Connection c, int id, int jumlah) throws SQLException {
        return JdbcHelper.update(c, "UPDATE detail_snack SET stok = stok + ? WHERE id_detail_snack = ?", jumlah, id);
    }
}
