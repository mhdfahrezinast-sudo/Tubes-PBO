package com.bioskop.dao;

import com.bioskop.model.Studio;
import com.bioskop.util.JdbcHelper;
import com.bioskop.util.JdbcHelper.RowMapper;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class StudioDAO {
    /** Kapasitas dihitung dari jumlah kursi, tidak disimpan di tabel. */
    private static final String SELECT =
            "SELECT s.id_studio, s.id_cabang, s.nama_studio, " +
            "(SELECT COUNT(*) FROM kursi k WHERE k.id_studio = s.id_studio) AS kapasitas FROM studio s ";

    static final RowMapper<Studio> MAPPER = rs -> {
        Studio s = new Studio();
        s.setIdStudio(rs.getInt("id_studio"));
        s.setIdCabang(rs.getInt("id_cabang"));
        s.setNamaStudio(rs.getString("nama_studio"));
        s.setKapasitasKursi(rs.getInt("kapasitas"));
        return s;
    };

    public List<Studio> findByCabang(Connection c, int idCabang) throws SQLException {
        return JdbcHelper.list(c, SELECT + "WHERE s.id_cabang = ? ORDER BY s.nama_studio", MAPPER, idCabang);
    }
    public Optional<Studio> findById(Connection c, int id) throws SQLException {
        return JdbcHelper.one(c, SELECT + "WHERE s.id_studio = ?", MAPPER, id);
    }

    public boolean lock(Connection c, int id) throws SQLException {
        return !JdbcHelper.list(c, "SELECT id_studio FROM studio WHERE id_studio = ? FOR UPDATE",
                rs -> rs.getInt(1), id).isEmpty();
    }
    public int insert(Connection c, int idCabang, String nama) throws SQLException {
        return JdbcHelper.insert(c, "INSERT INTO studio (id_cabang, nama_studio) VALUES (?,?)", idCabang, nama);
    }
    public int update(Connection c, int id, String nama) throws SQLException {
        return JdbcHelper.update(c, "UPDATE studio SET nama_studio = ? WHERE id_studio = ?", nama, id);
    }
    public int delete(Connection c, int id) throws SQLException {
        return JdbcHelper.update(c, "DELETE FROM studio WHERE id_studio = ?", id);
    }
}
