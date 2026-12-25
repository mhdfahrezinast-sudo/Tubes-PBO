package com.bioskop.dao;

import com.bioskop.model.*;
import com.bioskop.util.JdbcHelper;
import com.bioskop.util.JdbcHelper.RowMapper;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public class JadwalDAO {

    /** Kolom jadwal lengkap dengan film, studio, dan cabang. Dipakai ulang oleh TiketDAO. */
    static final String COLUMNS =
            "j.id_jadwal, j.tanggal, j.jam_mulai, j.harga_tiket, " +
            "f.id_film, f.id_admin AS film_admin, f.judul, f.genre, f.durasi_menit, " +
            "s.id_studio, s.id_cabang, s.nama_studio, " +
            "cb.id_daerah, cb.id_admin AS cabang_admin, cb.nama_cabang, cb.alamat ";

    static final String JOINS =
            "FROM jadwal_tayang j " +
            "JOIN film f ON f.id_film = j.id_film " +
            "JOIN studio s ON s.id_studio = j.id_studio " +
            "JOIN cabang_bioskop cb ON cb.id_cabang = s.id_cabang ";

    private static final String SELECT = "SELECT " + COLUMNS + JOINS;

    static JadwalTayang map(java.sql.ResultSet rs) throws SQLException {
        Film f = new Film();
        f.setIdFilm(rs.getInt("id_film"));
        f.setIdAdmin(rs.getInt("film_admin"));
        f.setJudul(rs.getString("judul"));
        f.setGenre(rs.getString("genre"));
        f.setDurasiMenit(rs.getInt("durasi_menit"));

        CabangBioskop cb = new CabangBioskop();
        cb.setIdCabang(rs.getInt("id_cabang"));
        cb.setIdDaerah(rs.getInt("id_daerah"));
        cb.setIdAdmin(rs.getInt("cabang_admin"));
        cb.setNamaCabang(rs.getString("nama_cabang"));
        cb.setAlamat(rs.getString("alamat"));

        Studio s = new Studio();
        s.setIdStudio(rs.getInt("id_studio"));
        s.setIdCabang(rs.getInt("id_cabang"));
        s.setNamaStudio(rs.getString("nama_studio"));
        s.setCabang(cb);

        JadwalTayang j = new JadwalTayang();
        j.setIdJadwal(rs.getInt("id_jadwal"));
        j.setTanggal(JdbcHelper.getDate(rs, "tanggal"));
        j.setJamMulai(JdbcHelper.getTime(rs, "jam_mulai"));
        j.setHargaTiket(rs.getBigDecimal("harga_tiket"));
        j.setFilm(f);
        j.setStudio(s);
        return j;
    }

    private static final RowMapper<JadwalTayang> MAPPER = JadwalDAO::map;

    public Optional<JadwalTayang> findById(Connection c, int id) throws SQLException {
        return JdbcHelper.one(c, SELECT + "WHERE j.id_jadwal = ?", MAPPER, id);
    }

    /** Mengunci baris jadwal sampai transaksi selesai (mencegah dua orang memesan kursi yang sama). */
    public boolean lock(Connection c, int id) throws SQLException {
        return !JdbcHelper.list(c, "SELECT id_jadwal FROM jadwal_tayang WHERE id_jadwal = ? FOR UPDATE",
                rs -> rs.getInt(1), id).isEmpty();
    }

    public List<JadwalTayang> findAll(Connection c) throws SQLException {
        return JdbcHelper.list(c, SELECT + "ORDER BY j.tanggal, j.jam_mulai, s.nama_studio", MAPPER);
    }

    /** Jadwal mendatang untuk satu film di satu cabang. */
    public List<JadwalTayang> findMendatang(Connection c, int idFilm, int idCabang, LocalDateTime sekarang) throws SQLException {
        return JdbcHelper.list(c,
                SELECT + "WHERE j.id_film = ? AND s.id_cabang = ? AND TIMESTAMP(j.tanggal, j.jam_mulai) > ? " +
                "ORDER BY j.tanggal, j.jam_mulai", MAPPER, idFilm, idCabang, sekarang);
    }

    public int insert(Connection c, int idFilm, int idStudio, LocalDate tgl, LocalTime jam, BigDecimal harga) throws SQLException {
        return JdbcHelper.insert(c,
                "INSERT INTO jadwal_tayang (id_film, id_studio, tanggal, jam_mulai, harga_tiket) VALUES (?,?,?,?,?)",
                idFilm, idStudio, tgl, jam, harga);
    }

    public int update(Connection c, int id, int idFilm, int idStudio, LocalDate tgl, LocalTime jam) throws SQLException {
        return JdbcHelper.update(c,
                "UPDATE jadwal_tayang SET id_film=?, id_studio=?, tanggal=?, jam_mulai=? WHERE id_jadwal=?",
                idFilm, idStudio, tgl, jam, id);
    }

    public int updateHarga(Connection c, int id, BigDecimal harga) throws SQLException {
        return JdbcHelper.update(c, "UPDATE jadwal_tayang SET harga_tiket = ? WHERE id_jadwal = ?", harga, id);
    }

    public int delete(Connection c, int id) throws SQLException {
        return JdbcHelper.update(c, "DELETE FROM jadwal_tayang WHERE id_jadwal = ?", id);
    }

    /**
     * Jumlah jadwal lain di studio & tanggal yang sama yang waktunya bertabrakan
     * dengan [jam, jam + durasi). Jadwal dengan id = excludeId diabaikan (untuk edit).
     */
    public long countBentrok(Connection c, int idStudio, LocalDate tgl, LocalTime jam, int durasiMenit, int excludeId) throws SQLException {
        return JdbcHelper.count(c,
                "SELECT COUNT(*) FROM jadwal_tayang j JOIN film f ON f.id_film = j.id_film " +
                "WHERE j.id_studio = ? AND j.tanggal = ? AND j.id_jadwal <> ? " +
                "AND j.jam_mulai < ADDTIME(?, SEC_TO_TIME(? * 60)) " +
                "AND ADDTIME(j.jam_mulai, SEC_TO_TIME(f.durasi_menit * 60)) > ?",
                idStudio, tgl, excludeId, jam, durasiMenit, jam);
    }

    /** Jumlah tiket aktif (pemesanan belum BATAL) pada sebuah jadwal. */
    public long countTiketAktif(Connection c, int idJadwal) throws SQLException {
        return JdbcHelper.count(c,
                "SELECT COUNT(*) FROM tiket t JOIN pemesanan p ON p.id_pemesanan = t.id_pemesanan " +
                "WHERE t.id_jadwal = ? AND p.status_bayar <> 'BATAL'", idJadwal);
    }
}
