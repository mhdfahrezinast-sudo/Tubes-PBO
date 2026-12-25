package com.bioskop;

import com.bioskop.config.Database;
import com.bioskop.ui.Console;

/** Titik masuk aplikasi (versi console). Versi Swing nanti cukup memanggil service yang sama. */
public class Main {
    public static void main(String[] args) {
        try {
            Database.read(c -> c.isValid(3));
        } catch (RuntimeException e) {
            System.err.println("Tidak dapat terhubung ke database MySQL.\n" + e.getMessage()
                    + "\nPeriksa db.properties (url/user/password) dan pastikan schema.sql + seed.sql sudah dijalankan.");
            System.exit(1);
        }
        new Console().jalankan();
    }
}
