package com.bioskop.ui;

import com.bioskop.util.AppException;

import java.io.Console;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;
import java.util.function.Function;

/** Pembaca input console. Semua input salah akan ditanyakan ulang, tidak melempar error. */
public class Input {
    private final Scanner sc = new Scanner(System.in);

    public String text(String prompt) {
        System.out.print(prompt + ": ");
        return sc.hasNextLine() ? sc.nextLine().trim() : "";
    }

    public String password(String prompt) {
        Console console = System.console();
        if (console != null) {
            char[] p = console.readPassword(prompt + ": ");
            return p == null ? "" : new String(p);
        }
        return text(prompt);   // IDE tidak menyediakan console: password terlihat
    }

    public int integer(String prompt) {
        while (true) {
            String s = text(prompt);
            try { return Integer.parseInt(s); }
            catch (NumberFormatException e) { System.out.println("  ! Masukkan angka bulat."); }
        }
    }

    public int integer(String prompt, int min, int max) {
        while (true) {
            int v = integer(prompt);
            if (v >= min && v <= max) return v;
            System.out.println("  ! Pilihan harus " + min + " - " + max + ".");
        }
    }

    public BigDecimal decimal(String prompt) {
        while (true) {
            String s = text(prompt).replace(".", "").replace(",", ".");   // "50.000" -> 50000
            try { return new BigDecimal(s); }
            catch (NumberFormatException e) { System.out.println("  ! Masukkan angka, contoh: 50000"); }
        }
    }

    public LocalDate date(String prompt) {
        while (true) {
            try { return LocalDate.parse(text(prompt + " (yyyy-MM-dd)")); }
            catch (DateTimeParseException e) { System.out.println("  ! Format tanggal salah, contoh: 2026-12-31"); }
        }
    }

    public LocalTime time(String prompt) {
        while (true) {
            try { return LocalTime.parse(text(prompt + " (HH:mm)")); }
            catch (DateTimeParseException e) { System.out.println("  ! Format jam salah, contoh: 19:30"); }
        }
    }

    public boolean yesNo(String prompt) {
        while (true) {
            String s = text(prompt + " (y/n)").toLowerCase();
            if (s.equals("y") || s.equals("ya")) return true;
            if (s.equals("n") || s.equals("t") || s.equals("tidak")) return false;
        }
    }

    /** Menampilkan daftar bernomor; mengembalikan item terpilih atau null bila 0 (batal). */
    public <T> T pilih(String judul, List<T> items, Function<T, String> label) {
        if (items.isEmpty()) { System.out.println("  (tidak ada data)"); return null; }
        System.out.println("\n" + judul);
        for (int i = 0; i < items.size(); i++) System.out.printf("  %2d. %s%n", i + 1, label.apply(items.get(i)));
        System.out.println("   0. Kembali / batal");
        int n = integer("Pilih", 0, items.size());
        return n == 0 ? null : items.get(n - 1);
    }

    /** Menjalankan aksi; AppException ditampilkan sebagai pesan, bukan crash. */
    public void aman(Runnable aksi) {
        try { aksi.run(); }
        catch (AppException e) { System.out.println("  ! " + e.getMessage()); }
        catch (RuntimeException e) { System.out.println("  ! Terjadi kesalahan tak terduga: " + e); }
    }

    public void tekanEnter() { text("\n(Enter untuk lanjut)"); }
}
