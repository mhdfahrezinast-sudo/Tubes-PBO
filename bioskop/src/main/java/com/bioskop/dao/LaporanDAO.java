package com.bioskop.dao;

import com.bioskop.model.LaporanFilm;
import com.bioskop.model.LaporanHarian;
import com.bioskop.util.JdbcHelper;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Query agregasi untuk laporan penjualan. Hanya pemesanan berstatus LUNAS yang dihitung. */
public class LaporanDAO {

    /** idCabang 0 = semua cabang. Satu pemesanan selalu berisi tiket dari satu cabang. */
    private static final String FILTER_CABANG =
            "AND (? = 0 OR EXISTS (SELECT 1 FROM tiket tc " +
            "JOIN jadwal_tayang jc ON jc.id_jadwal = tc.id_jadwal " +
            "JOIN studio sc ON sc.id_studio = jc.id_studio " +
            "WHERE tc.id_pemesanan = p.id_pemesanan AND sc.id_cabang = ?)) ";

    public List<LaporanHarian> harian(Connection c, LocalDate dari, LocalDate sampai, int idCabang) throws SQLException {
        return JdbcHelper.list(c,
                "SELECT DATE(p.tanggal_pesan) AS tgl, COUNT(*) AS jml_pemesanan, " +
                "       COALESCE(SUM(tk.jml), 0) AS jml_tiket, " +
                "       COALESCE(SUM(p.total_bayar), 0) AS total, " +
                "       COALESCE(SUM(sn.sub), 0) AS snack " +
                "FROM pemesanan p " +
                "LEFT JOIN (SELECT id_pemesanan, COUNT(*) AS jml FROM tiket GROUP BY id_pemesanan) tk " +
                "       ON tk.id_pemesanan = p.id_pemesanan " +
                "LEFT JOIN (SELECT id_pemesanan, SUM(subtotal) AS sub FROM snack GROUP BY id_pemesanan) sn " +
                "       ON sn.id_pemesanan = p.id_pemesanan " +
                "WHERE p.status_bayar = 'LUNAS' AND DATE(p.tanggal_pesan) BETWEEN ? AND ? " + FILTER_CABANG +
                "GROUP BY DATE(p.tanggal_pesan) ORDER BY tgl",
                rs -> {
                    LaporanHarian h = new LaporanHarian();
                    h.setTanggal(JdbcHelper.getDate(rs, "tgl"));
                    h.setJumlahPemesanan(rs.getInt("jml_pemesanan"));
                    h.setJumlahTiket(rs.getInt("jml_tiket"));
                    BigDecimal total = rs.getBigDecimal("total");
                    BigDecimal snack = rs.getBigDecimal("snack");
                    h.setPendapatanSnack(snack);
                    h.setPendapatanTiket(total.subtract(snack));   // sisa setelah snack = pendapatan tiket
                    return h;
                }, dari, sampai, idCabang, idCabang);
    }

    public List<LaporanFilm> perFilm(Connection c, LocalDate dari, LocalDate sampai, int idCabang) throws SQLException {
        return JdbcHelper.list(c,
                "SELECT f.judul, COUNT(t.id_tiket) AS jml " +
                "FROM tiket t " +
                "JOIN pemesanan p ON p.id_pemesanan = t.id_pemesanan " +
                "JOIN jadwal_tayang j ON j.id_jadwal = t.id_jadwal " +
                "JOIN film f ON f.id_film = j.id_film " +
                "WHERE p.status_bayar = 'LUNAS' AND DATE(p.tanggal_pesan) BETWEEN ? AND ? " + FILTER_CABANG +
                "GROUP BY f.id_film, f.judul ORDER BY jml DESC, f.judul",
                rs -> new LaporanFilm(rs.getString("judul"), rs.getInt("jml")), dari, sampai, idCabang, idCabang);
    }
}
