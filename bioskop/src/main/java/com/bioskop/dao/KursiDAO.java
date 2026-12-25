package com.bioskop.dao;

import com.bioskop.model.Kursi;
import com.bioskop.util.JdbcHelper;
import com.bioskop.util.JdbcHelper.RowMapper;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class KursiDAO {
    static final RowMapper<Kursi> MAPPER = rs ->
            new Kursi(rs.getInt("id_kursi"), rs.getInt("id_studio"), rs.getString("baris").charAt(0), rs.getInt("nomor"));

    public List<Kursi> findByStudio(Connection c, int idStudio) throws SQLException {
        return JdbcHelper.list(c, "SELECT * FROM kursi WHERE id_studio = ? ORDER BY baris, nomor", MAPPER, idStudio);
    }

    public Optional<Kursi> findById(Connection c, int idKursi) throws SQLException {
        return JdbcHelper.one(c, "SELECT * FROM kursi WHERE id_kursi = ?", MAPPER, idKursi);
    }

    /** Kursi studio yang belum terpakai tiket aktif (pemesanan PENDING/LUNAS) pada jadwal tertentu. */
    public List<Kursi> findTersedia(Connection c, int idStudio, int idJadwal) throws SQLException {
        return JdbcHelper.list(c,
                "SELECT k.* FROM kursi k WHERE k.id_studio = ? AND k.id_kursi NOT IN (" +
                "  SELECT t.id_kursi FROM tiket t JOIN pemesanan p ON p.id_pemesanan = t.id_pemesanan " +
                "  WHERE t.id_jadwal = ? AND p.status_bayar <> 'BATAL') " +
                "ORDER BY k.baris, k.nomor", MAPPER, idStudio, idJadwal);
    }

    /** @return true bila kursi baru dibuat, false bila sudah ada. */
    public boolean insertJikaBelumAda(Connection c, int idStudio, char baris, int nomor) throws SQLException {
        return JdbcHelper.update(c, "INSERT IGNORE INTO kursi (id_studio, baris, nomor) VALUES (?,?,?)",
                idStudio, baris, nomor) > 0;
    }

    public int delete(Connection c, int idKursi) throws SQLException {
        return JdbcHelper.update(c, "DELETE FROM kursi WHERE id_kursi = ?", idKursi);
    }

    public int deleteByStudio(Connection c, int idStudio) throws SQLException {
        return JdbcHelper.update(c, "DELETE FROM kursi WHERE id_studio = ?", idStudio);
    }
}
