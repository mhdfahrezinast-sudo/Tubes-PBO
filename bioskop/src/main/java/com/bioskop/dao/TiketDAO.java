package com.bioskop.dao;

import com.bioskop.enums.StatusCetak;
import com.bioskop.model.Kursi;
import com.bioskop.model.Tiket;
import com.bioskop.util.JdbcHelper;
import com.bioskop.util.JdbcHelper.RowMapper;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class TiketDAO {
    private static final String SELECT =
            "SELECT t.id_tiket, t.id_pemesanan, t.kode_tiket, t.status_cetak, " +
            "k.id_kursi, k.baris, k.nomor, " + JadwalDAO.COLUMNS +
            "FROM tiket t " +
            "JOIN kursi k ON k.id_kursi = t.id_kursi " +
            "JOIN jadwal_tayang j ON j.id_jadwal = t.id_jadwal " +
            "JOIN film f ON f.id_film = j.id_film " +
            "JOIN studio s ON s.id_studio = j.id_studio " +
            "JOIN cabang_bioskop cb ON cb.id_cabang = s.id_cabang ";

    private static final RowMapper<Tiket> MAPPER = rs -> {
        Tiket t = new Tiket();
        t.setIdTiket(rs.getInt("id_tiket"));
        t.setIdPemesanan(rs.getInt("id_pemesanan"));
        t.setKodeTiket(rs.getString("kode_tiket"));
        t.setStatusCetak(StatusCetak.valueOf(rs.getString("status_cetak")));
        t.setKursi(new Kursi(rs.getInt("id_kursi"), rs.getInt("id_studio"),
                rs.getString("baris").charAt(0), rs.getInt("nomor")));
        t.setJadwalTayang(JadwalDAO.map(rs));
        return t;
    };

    public int insert(Connection c, int idPemesanan, int idJadwal, int idKursi, String kode) throws SQLException {
        return JdbcHelper.insert(c,
                "INSERT INTO tiket (id_pemesanan, id_jadwal, id_kursi, kode_tiket) VALUES (?,?,?,?)",
                idPemesanan, idJadwal, idKursi, kode);
    }

    public List<Tiket> findByPemesanan(Connection c, int idPemesanan) throws SQLException {
        return JdbcHelper.list(c, SELECT + "WHERE t.id_pemesanan = ? ORDER BY k.baris, k.nomor", MAPPER, idPemesanan);
    }

    public Optional<Tiket> findById(Connection c, int idTiket) throws SQLException {
        return JdbcHelper.one(c, SELECT + "WHERE t.id_tiket = ?", MAPPER, idTiket);
    }

    public Optional<Tiket> findByKode(Connection c, String kode) throws SQLException {
        return JdbcHelper.one(c, SELECT + "WHERE t.kode_tiket = ?", MAPPER, kode);
    }

    /** Tiket LUNAS di cabang tertentu, terbaru dulu — dipakai Kasir untuk cetak ulang. */
    public List<Tiket> findByCabang(Connection c, int idCabang) throws SQLException {
        return JdbcHelper.list(c, SELECT +
                "JOIN pemesanan p ON p.id_pemesanan = t.id_pemesanan " +
                "WHERE p.status_bayar = 'LUNAS' AND s.id_cabang = ? " +
                "ORDER BY t.id_tiket DESC LIMIT 200", MAPPER, idCabang);
    }

    /** Apakah kursi sudah dipakai tiket aktif (pemesanan belum BATAL) pada jadwal ini. */
    public boolean kursiSudahDipesan(Connection c, int idJadwal, int idKursi) throws SQLException {
        return JdbcHelper.count(c,
                "SELECT COUNT(*) FROM tiket t JOIN pemesanan p ON p.id_pemesanan = t.id_pemesanan " +
                "WHERE t.id_jadwal = ? AND t.id_kursi = ? AND p.status_bayar <> 'BATAL'", idJadwal, idKursi) > 0;
    }

    public int updateStatusCetak(Connection c, int idTiket, StatusCetak status) throws SQLException {
        return JdbcHelper.update(c, "UPDATE tiket SET status_cetak = ? WHERE id_tiket = ?", status, idTiket);
    }
}
