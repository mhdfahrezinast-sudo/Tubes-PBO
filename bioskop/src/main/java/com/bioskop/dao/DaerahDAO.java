package com.bioskop.dao;

import com.bioskop.model.Daerah;
import com.bioskop.util.JdbcHelper;
import com.bioskop.util.JdbcHelper.RowMapper;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class DaerahDAO {
    static final RowMapper<Daerah> MAPPER = rs -> new Daerah(rs.getInt("id_daerah"), rs.getString("nama_daerah"));

    public List<Daerah> findAll(Connection c) throws SQLException {
        return JdbcHelper.list(c, "SELECT * FROM daerah ORDER BY nama_daerah", MAPPER);
    }
    public Optional<Daerah> findById(Connection c, int id) throws SQLException {
        return JdbcHelper.one(c, "SELECT * FROM daerah WHERE id_daerah = ?", MAPPER, id);
    }
    public int insert(Connection c, String nama) throws SQLException {
        return JdbcHelper.insert(c, "INSERT INTO daerah (nama_daerah) VALUES (?)", nama);
    }
    public int update(Connection c, int id, String nama) throws SQLException {
        return JdbcHelper.update(c, "UPDATE daerah SET nama_daerah = ? WHERE id_daerah = ?", nama, id);
    }
    public int delete(Connection c, int id) throws SQLException {
        return JdbcHelper.update(c, "DELETE FROM daerah WHERE id_daerah = ?", id);
    }
}
