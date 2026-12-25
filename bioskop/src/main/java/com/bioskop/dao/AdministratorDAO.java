package com.bioskop.dao;

import com.bioskop.model.Administrator;
import com.bioskop.util.JdbcHelper.RowMapper;

public class AdministratorDAO extends AbstractUserDAO<Administrator> {
    @Override protected String table() { return "administrator"; }
    @Override protected String idColumn() { return "id_admin"; }
    @Override protected RowMapper<Administrator> mapper() {
        return rs -> {
            Administrator a = new Administrator(rs.getString("nama"), rs.getString("email"), rs.getString("password"));
            a.setIdAdmin(rs.getInt("id_admin"));
            return a;
        };
    }
}
