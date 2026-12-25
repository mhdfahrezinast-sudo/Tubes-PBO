package com.bioskop.dao;

import com.bioskop.model.Film;
import com.bioskop.util.JdbcHelper;
import com.bioskop.util.JdbcHelper.RowMapper;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class FilmDAO {
    static final RowMapper<Film> MAPPER = rs -> {
        Film f = new Film();
        f.setIdFilm(rs.getInt("id_film"));
        f.setIdAdmin(rs.getInt("id_admin"));
        f.setJudul(rs.getString("judul"));
        f.setGenre(rs.getString("genre"));
        f.setDurasiMenit(rs.getInt("durasi_menit"));
        return f;
    };

    public List<Film> findAll(Connection c) throws SQLException {
        return JdbcHelper.list(c, "SELECT * FROM film ORDER BY judul", MAPPER);
    }
    public Optional<Film> findById(Connection c, int id) throws SQLException {
        return JdbcHelper.one(c, "SELECT * FROM film WHERE id_film = ?", MAPPER, id);
    }

    /** Film yang masih punya jadwal tayang mendatang di cabang tertentu. */
    public List<Film> findTayangDiCabang(Connection c, int idCabang, LocalDateTime sekarang) throws SQLException {
        return JdbcHelper.list(c,
                "SELECT DISTINCT f.* FROM film f " +
                "JOIN jadwal_tayang j ON j.id_film = f.id_film " +
                "JOIN studio s ON s.id_studio = j.id_studio " +
                "WHERE s.id_cabang = ? AND TIMESTAMP(j.tanggal, j.jam_mulai) > ? ORDER BY f.judul",
                MAPPER, idCabang, sekarang);
    }

    public int insert(Connection c, int idAdmin, String judul, String genre, int durasi) throws SQLException {
        return JdbcHelper.insert(c, "INSERT INTO film (id_admin, judul, genre, durasi_menit) VALUES (?,?,?,?)",
                idAdmin, judul, genre, durasi);
    }
    public int update(Connection c, int id, int idAdmin, String judul, String genre, int durasi) throws SQLException {
        return JdbcHelper.update(c, "UPDATE film SET id_admin=?, judul=?, genre=?, durasi_menit=? WHERE id_film=?",
                idAdmin, judul, genre, durasi, id);
    }
    public int delete(Connection c, int id) throws SQLException {
        return JdbcHelper.update(c, "DELETE FROM film WHERE id_film = ?", id);
    }
}
