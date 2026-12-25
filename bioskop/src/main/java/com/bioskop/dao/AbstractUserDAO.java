package com.bioskop.dao;

import com.bioskop.model.User;
import com.bioskop.util.JdbcHelper;
import com.bioskop.util.JdbcHelper.RowMapper;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

/** Operasi umum untuk keempat tabel aktor (administrator, kasir, petugas_makanan, pelanggan). */
public abstract class AbstractUserDAO<T extends User> {

    protected abstract String table();
    protected abstract String idColumn();
    protected abstract RowMapper<T> mapper();

    public Optional<T> findByEmail(Connection c, String email) throws SQLException {
        return JdbcHelper.one(c, "SELECT * FROM " + table() + " WHERE email = ?", mapper(), email);
    }

    public Optional<T> findById(Connection c, int id) throws SQLException {
        return JdbcHelper.one(c, "SELECT * FROM " + table() + " WHERE " + idColumn() + " = ?", mapper(), id);
    }

    public boolean existsEmail(Connection c, String email) throws SQLException {
        return JdbcHelper.count(c, "SELECT COUNT(*) FROM " + table() + " WHERE email = ?", email) > 0;
    }
}
