package com.bioskop.dao;

import com.bioskop.model.Kasir;
import com.bioskop.util.JdbcHelper.RowMapper;

public class KasirDAO extends AbstractUserDAO<Kasir> {
    @Override protected String table() { return "kasir"; }
    @Override protected String idColumn() { return "id_kasir"; }
    @Override protected RowMapper<Kasir> mapper() {
        return rs -> {
            Kasir k = new Kasir(rs.getString("nama"), rs.getString("email"), rs.getString("password"));
            k.setIdKasir(rs.getInt("id_kasir"));
            k.setIdCabang(rs.getInt("id_cabang"));
            return k;
        };
    }
}
