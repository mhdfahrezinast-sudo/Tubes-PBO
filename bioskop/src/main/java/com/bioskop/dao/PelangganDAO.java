package com.bioskop.dao;

import com.bioskop.model.Pelanggan;
import com.bioskop.util.JdbcHelper;
import com.bioskop.util.JdbcHelper.RowMapper;

import java.sql.Connection;
import java.sql.SQLException;

public class PelangganDAO extends AbstractUserDAO<Pelanggan> {
    @Override protected String table() { return "pelanggan"; }
    @Override protected String idColumn() { return "id_pelanggan"; }
    @Override protected RowMapper<Pelanggan> mapper() {
        return rs -> {
            Pelanggan p = new Pelanggan(rs.getString("nama"), rs.getString("email"),
                    rs.getString("password"), rs.getString("no_hp"));
            p.setIdPelanggan(rs.getInt("id_pelanggan"));
            return p;
        };
    }

    /** @return id_pelanggan baru. Password harus sudah berupa hash. */
    public int insert(Connection c, Pelanggan p) throws SQLException {
        return JdbcHelper.insert(c,
                "INSERT INTO pelanggan (nama, email, password, no_hp) VALUES (?,?,?,?)",
                p.getNama(), p.getEmail(), p.getPassword(), p.getNoHp());
    }
}
