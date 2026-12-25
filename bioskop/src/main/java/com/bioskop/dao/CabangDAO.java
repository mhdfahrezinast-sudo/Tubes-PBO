package com.bioskop.dao;

import com.bioskop.model.CabangBioskop;
import com.bioskop.util.JdbcHelper;
import com.bioskop.util.JdbcHelper.RowMapper;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class CabangDAO {
    static final RowMapper<CabangBioskop> MAPPER = rs -> {
        CabangBioskop c = new CabangBioskop();
        c.setIdCabang(rs.getInt("id_cabang"));
        c.setIdDaerah(rs.getInt("id_daerah"));
        c.setIdAdmin(rs.getInt("id_admin"));
        c.setNamaCabang(rs.getString("nama_cabang"));
        c.setAlamat(rs.getString("alamat"));
        return c;
    };

    public List<CabangBioskop> findAll(Connection c) throws SQLException {
        return JdbcHelper.list(c, "SELECT * FROM cabang_bioskop ORDER BY nama_cabang", MAPPER);
    }
    public List<CabangBioskop> findByDaerah(Connection c, int idDaerah) throws SQLException {
        return JdbcHelper.list(c, "SELECT * FROM cabang_bioskop WHERE id_daerah = ? ORDER BY nama_cabang", MAPPER, idDaerah);
    }
    public Optional<CabangBioskop> findById(Connection c, int id) throws SQLException {
        return JdbcHelper.one(c, "SELECT * FROM cabang_bioskop WHERE id_cabang = ?", MAPPER, id);
    }
    public int insert(Connection c, int idDaerah, int idAdmin, String nama, String alamat) throws SQLException {
        return JdbcHelper.insert(c,
                "INSERT INTO cabang_bioskop (id_daerah, id_admin, nama_cabang, alamat) VALUES (?,?,?,?)",
                idDaerah, idAdmin, nama, alamat);
    }
    public int update(Connection c, int id, int idDaerah, int idAdmin, String nama, String alamat) throws SQLException {
        return JdbcHelper.update(c,
                "UPDATE cabang_bioskop SET id_daerah=?, id_admin=?, nama_cabang=?, alamat=? WHERE id_cabang=?",
                idDaerah, idAdmin, nama, alamat, id);
    }
    public int delete(Connection c, int id) throws SQLException {
        return JdbcHelper.update(c, "DELETE FROM cabang_bioskop WHERE id_cabang = ?", id);
    }
}
