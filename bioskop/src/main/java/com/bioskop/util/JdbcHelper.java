package com.bioskop.util;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Pembungkus tipis PreparedStatement supaya DAO tetap ringkas. Semua query memakai parameter (anti SQL injection). */
public final class JdbcHelper {

    @FunctionalInterface
    public interface RowMapper<T> { T map(ResultSet rs) throws SQLException; }

    private JdbcHelper() {}

    private static void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object p = params[i];
            int idx = i + 1;
            if (p == null)                       ps.setObject(idx, null);
            else if (p instanceof LocalDate)     ps.setDate(idx, Date.valueOf((LocalDate) p));
            else if (p instanceof LocalTime)     ps.setTime(idx, Time.valueOf((LocalTime) p));
            else if (p instanceof LocalDateTime) ps.setTimestamp(idx, Timestamp.valueOf((LocalDateTime) p));
            else if (p instanceof Enum)          ps.setString(idx, ((Enum<?>) p).name());
            else if (p instanceof Character)     ps.setString(idx, p.toString());
            else                                 ps.setObject(idx, p);
        }
    }

    public static <T> List<T> list(Connection c, String sql, RowMapper<T> mapper, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> out = new ArrayList<>();
                while (rs.next()) out.add(mapper.map(rs));
                return out;
            }
        }
    }

    public static <T> Optional<T> one(Connection c, String sql, RowMapper<T> mapper, Object... params) throws SQLException {
        List<T> rows = list(c, sql, mapper, params);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    /** Untuk SELECT COUNT(*) / SUM dsb. */
    public static long count(Connection c, String sql, Object... params) throws SQLException {
        return one(c, sql, rs -> rs.getLong(1), params).orElse(0L);
    }

    /** INSERT / UPDATE / DELETE. Mengembalikan jumlah baris yang terpengaruh. */
    public static int update(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        }
    }

    /** INSERT dan kembalikan id auto-increment yang dihasilkan. */
    public static int insert(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, params);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
                throw new SQLException("Tidak ada id yang dihasilkan");
            }
        }
    }

    // ---- pembaca kolom nullable ----
    public static Integer getIntOrNull(ResultSet rs, String col) throws SQLException {
        int v = rs.getInt(col);
        return rs.wasNull() ? null : v;
    }
    public static LocalDate getDate(ResultSet rs, String col) throws SQLException {
        Date d = rs.getDate(col);
        return d == null ? null : d.toLocalDate();
    }
    public static LocalTime getTime(ResultSet rs, String col) throws SQLException {
        Time t = rs.getTime(col);
        return t == null ? null : t.toLocalTime();
    }
    public static LocalDateTime getDateTime(ResultSet rs, String col) throws SQLException {
        Timestamp t = rs.getTimestamp(col);
        return t == null ? null : t.toLocalDateTime();
    }
}
