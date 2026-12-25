package com.bioskop.service;

import com.bioskop.model.Pemesanan;
import com.bioskop.model.Tiket;
import com.bioskop.util.AppException;
import com.bioskop.util.Format;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Membuat teks tiket dan menyimpannya ke folder tiket-output/. (Nanti bisa diganti PDF/printer di UI Swing.) */
public final class TiketPrinter {
    public static final String JENIS_ETIKET = "E-TIKET";
    public static final String JENIS_FISIK = "TIKET FISIK";
    private static final Path OUTPUT_DIR = Paths.get("tiket-output");

    private TiketPrinter() {}

    public static String format(Tiket t, Pemesanan p, String jenis) {
        String garis = "=".repeat(46);
        StringBuilder sb = new StringBuilder();
        sb.append(garis).append('\n');
        sb.append(center("BIOSKOP - " + jenis, 46)).append('\n');
        sb.append(garis).append('\n');
        sb.append(String.format("%-12s: %s%n", "Kode Tiket", t.getKodeTiket()));
        sb.append(String.format("%-12s: %s%n", "Film", t.getFilm().getJudul()));
        sb.append(String.format("%-12s: %s%n", "Cabang", t.getStudio().getCabang().getNamaCabang()));
        sb.append(String.format("%-12s: %s%n", "Studio", t.getStudio().getNamaStudio()));
        sb.append(String.format("%-12s: %s%n", "Tanggal", Format.tanggal(t.getJadwalTayang().getTanggal())));
        sb.append(String.format("%-12s: %s - %s%n", "Jam", Format.jam(t.getJadwalTayang().getJamMulai()),
                Format.jam(t.getJadwalTayang().getWaktuSelesai().toLocalTime())));
        sb.append(String.format("%-12s: %s%n", "Kursi", t.getKursi().getKode()));
        sb.append(String.format("%-12s: #%d%n", "Pemesanan", p.getIdPemesanan()));
        sb.append(garis).append('\n');
        return sb.toString();
    }

    public static Path simpan(String teks, Tiket t, String jenis) {
        try {
            Files.createDirectories(OUTPUT_DIR);
            String prefix = JENIS_ETIKET.equals(jenis) ? "e-tiket-" : "tiket-fisik-";
            Path file = OUTPUT_DIR.resolve(prefix + t.getKodeTiket() + ".txt");
            Files.write(file, teks.getBytes(StandardCharsets.UTF_8));
            return file;
        } catch (IOException e) {
            throw new AppException("Gagal menyimpan file tiket: " + e.getMessage(), e);
        }
    }

    private static String center(String s, int width) {
        int pad = Math.max(0, (width - s.length()) / 2);
        return " ".repeat(pad) + s;
    }
}
