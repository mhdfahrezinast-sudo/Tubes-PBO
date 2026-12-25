package com.bioskop.config;

import com.bioskop.util.AppException;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Properties;

/**
 * Pusat koneksi JDBC + pembungkus transaksi.
 *
 * Pemakaian di service:
 *   Database.read(c -> dao.findAll(c));             // query tanpa transaksi
 *   Database.tx(c -> { dao.insert(c, ..); ... });   // commit otomatis, rollback bila error
 */
public final class Database {

    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = Database.class.getResourceAsStream("/db.properties")) {
            if (in != null) PROPS.load(in);
        } catch (Exception e) {
            throw new ExceptionInInitializerError("Gagal membaca db.properties: " + e);
        }
    }

    private Database() {}

    /** Urutan prioritas: system property -> environment variable -> db.properties. */
    private static String setting(String propKey, String envKey, String def) {
        String v = System.getProperty(propKey);
        if (v == null || v.isEmpty()) v = System.getenv(envKey);
        if (v == null || v.isEmpty()) v = PROPS.getProperty(propKey);
        return v == null ? def : v;
    }

    public static int appInt(String key, int def) {
        try { return Integer.parseInt(PROPS.getProperty(key, String.valueOf(def)).trim()); }
        catch (NumberFormatException e) { return def; }
    }

    public static Connection getConnection() throws SQLException {
        String url  = setting("db.url", "DB_URL", null);
        String user = setting("db.user", "DB_USER", "root");
        String pass = setting("db.password", "DB_PASSWORD", "");
        if (url == null) throw new SQLException("db.url belum dikonfigurasi");
        return DriverManager.getConnection(url, user, pass);
    }

    @FunctionalInterface
    public interface Work<T> { T run(Connection c) throws SQLException; }

    /** Menjalankan query/aksi tunggal tanpa transaksi eksplisit. */
    public static <T> T read(Work<T> work) {
        try (Connection c = getConnection()) {
            return work.run(c);
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    /** Menjalankan beberapa operasi sebagai satu transaksi (all-or-nothing). */
    public static <T> T tx(Work<T> work) {
        try (Connection c = getConnection()) {
            c.setAutoCommit(false);
            // READ COMMITTED: setiap query melihat data terbaru yang sudah di-commit transaksi lain.
            // Penting agar pola "kunci baris -> cek -> tulis" tidak membaca snapshot lama.
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            try {
                T result = work.run(c);
                c.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                try { c.rollback(); } catch (SQLException ignore) { /* abaikan */ }
                if (e instanceof SQLException) throw translate((SQLException) e);
                throw (RuntimeException) e;
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    /** Versi tanpa nilai kembali dari {@link #tx(Work)}. */
    public static void txRun(VoidWork work) {
        tx(c -> { work.run(c); return null; });
    }

    @FunctionalInterface
    public interface VoidWork { void run(Connection c) throws SQLException; }

    /** Mengubah SQLException menjadi pesan yang ramah pengguna. */
    private static AppException translate(SQLException e) {
        int code = e.getErrorCode();
        if (e instanceof SQLIntegrityConstraintViolationException || code == 1451 || code == 1452 || code == 1062) {
            if (code == 1451) return new AppException("Data tidak dapat dihapus karena masih dipakai oleh data lain.", e);
            if (code == 1452) return new AppException("Data referensi tidak ditemukan (relasi tidak valid).", e);
            if (code == 1062) return new AppException("Data sudah ada (duplikat).", e);
        }
        return new AppException("Kesalahan database: " + e.getMessage(), e);
    }
}
