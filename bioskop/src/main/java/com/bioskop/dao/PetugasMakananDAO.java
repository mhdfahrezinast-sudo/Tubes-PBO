package com.bioskop.dao;

import com.bioskop.model.PetugasMakanan;
import com.bioskop.util.JdbcHelper.RowMapper;

public class PetugasMakananDAO extends AbstractUserDAO<PetugasMakanan> {
    @Override protected String table() { return "petugas_makanan"; }
    @Override protected String idColumn() { return "id_petugas"; }
    @Override protected RowMapper<PetugasMakanan> mapper() {
        return rs -> {
            PetugasMakanan p = new PetugasMakanan(rs.getString("nama"), rs.getString("email"), rs.getString("password"));
            p.setIdPetugas(rs.getInt("id_petugas"));
            return p;
        };
    }
}
