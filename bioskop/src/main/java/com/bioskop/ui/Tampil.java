package com.bioskop.ui;

import com.bioskop.model.*;
import com.bioskop.util.Format;

import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Cara menampilkan objek di console. Akan digantikan oleh komponen Swing. */
final class Tampil {
    private Tampil() {}

    static String jadwal(JadwalTayang j) {
        return String.format("%s %s - %s | %s | %s | %s", Format.tanggalPendek(j.getTanggal()), Format.jam(j.getJamMulai()),
                Format.jam(j.getWaktuSelesai().toLocalTime()), j.getStudio().getNamaStudio(),
                Format.rupiah(j.getHargaTiket()), j.getFilm().getJudul());
    }

    static String pemesananRingkas(Pemesanan p) {
        String film = p.getTiket().isEmpty() ? "-" : p.getTiket().get(0).getFilm().getJudul();
        String kursi = p.getTiket().stream().map(t -> t.getKursi().getKode()).collect(Collectors.joining(","));
        return String.format("#%d | %s | %s | kursi %s | %s | %s | %s", p.getIdPemesanan(), Format.waktu(p.getTanggalPesan()),
                film, kursi, Format.rupiah(p.getTotalBayar()), p.getStatusBayar(),
                p.getMetodePembayaran() == null ? "belum bayar" : p.getMetodePembayaran().getNama());
    }

    static void pemesananDetail(Pemesanan p) {
        System.out.println("\n--- Pemesanan #" + p.getIdPemesanan() + " (" + p.getStatusBayar() + ") ---");
        if (p.getNamaPelanggan() != null && !p.getNamaPelanggan().isEmpty()) System.out.println("Pelanggan : " + p.getNamaPelanggan());
        System.out.println("Waktu     : " + Format.waktu(p.getTanggalPesan()));
        for (Tiket t : p.getTiket()) {
            JadwalTayang j = t.getJadwalTayang();
            System.out.printf("Tiket     : %s | %s | %s %s | %s | kursi %s | %s%n", t.getKodeTiket(), j.getFilm().getJudul(),
                    Format.tanggalPendek(j.getTanggal()), Format.jam(j.getJamMulai()),
                    j.getStudio().getCabang().getNamaCabang() + " " + j.getStudio().getNamaStudio(),
                    t.getKursi().getKode(), t.getStatusCetak());
        }
        for (PesananSnack s : p.getPesananSnack())
            System.out.printf("Snack     : #%d %s x%d = %s [%s]%n", s.getIdPesananSnack(), s.getMenu().getNamaSnack(),
                    s.getJumlah(), Format.rupiah(s.getSubtotal()), s.getStatus());
        System.out.println("Metode    : " + (p.getMetodePembayaran() == null ? "-" : p.getMetodePembayaran().getNama()));
        System.out.println("TOTAL     : " + Format.rupiah(p.getTotalBayar()));
    }

    /** Denah kursi: [A1] kosong, [ X] terisi. */
    static void denahKursi(List<Kursi> semua, List<Kursi> tersedia) {
        Set<Integer> bebas = tersedia.stream().map(Kursi::getIdKursi).collect(Collectors.toSet());
        TreeMap<Character, StringBuilder> baris = new TreeMap<>();
        for (Kursi k : semua)
            baris.computeIfAbsent(k.getBaris(), x -> new StringBuilder())
                 .append(bebas.contains(k.getIdKursi()) ? String.format("[%-3s]", k.getKode()) : "[ X ]").append(' ');
        System.out.println("\n            === LAYAR ===");
        baris.forEach((b, sb) -> System.out.println("  " + b + "  " + sb));
        System.out.println("  [ X ] = sudah terisi");
    }
}
