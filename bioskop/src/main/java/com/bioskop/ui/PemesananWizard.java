package com.bioskop.ui;

import com.bioskop.model.*;
import com.bioskop.payment.BayarNonTunai;
import com.bioskop.payment.BayarTunai;
import com.bioskop.payment.MetodePembayaran;
import com.bioskop.service.KatalogService;
import com.bioskop.util.Format;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

/** Langkah pemilihan yang sama dipakai pelanggan & kasir: Daerah -> Cabang -> Film -> Jadwal -> Kursi. */
final class PemesananWizard {
    private PemesananWizard() {}

    static final class Pilihan {
        final JadwalTayang jadwal;
        final List<Integer> idKursi;
        Pilihan(JadwalTayang jadwal, List<Integer> idKursi) { this.jadwal = jadwal; this.idKursi = idKursi; }
    }

    /** @return pilihan lengkap, atau null bila dibatalkan di tengah jalan. */
    static Pilihan pilihJadwalDanKursi(Input in, KatalogService katalog) {
        Daerah daerah = in.pilih("Pilih daerah:", katalog.getDaftarDaerah(), Daerah::getNamaDaerah);
        if (daerah == null) return null;
        CabangBioskop cabang = in.pilih("Pilih cabang bioskop:", katalog.getCabangByDaerah(daerah.getIdDaerah()),
                c -> c.getNamaCabang() + " - " + c.getAlamat());
        if (cabang == null) return null;
        Film film = in.pilih("Pilih film (yang sedang tayang):", katalog.getFilmTayang(cabang.getIdCabang()), Film::getDetailFilm);
        if (film == null) return null;
        JadwalTayang jadwal = in.pilih("Pilih jadwal tayang:", katalog.getJadwal(film.getIdFilm(), cabang.getIdCabang()), Tampil::jadwal);
        if (jadwal == null) return null;

        List<Kursi> semua = katalog.getSemuaKursi(jadwal.getIdJadwal());
        while (true) {
            List<Kursi> tersedia = katalog.getKursiTersedia(jadwal.getIdJadwal());
            Tampil.denahKursi(semua, tersedia);
            String s = in.text("Masukkan kursi dipisah koma, mis. A1,A2 (kosong = batal)");
            if (s.isEmpty()) return null;
            List<Integer> dipilih = new ArrayList<>();
            boolean valid = true;
            for (String kode : s.toUpperCase().split("\\s*,\\s*")) {
                Kursi k = tersedia.stream().filter(x -> x.getKode().equals(kode.trim())).findFirst().orElse(null);
                if (k == null) { System.out.println("  ! Kursi " + kode + " tidak ada atau sudah terisi."); valid = false; break; }
                dipilih.add(k.getIdKursi());
            }
            if (!valid) continue;
            System.out.println("Anda memilih " + dipilih.size() + " kursi x " + Format.rupiah(jadwal.getHargaTiket())
                    + " = " + Format.rupiah(jadwal.getHargaTiket().multiply(java.math.BigDecimal.valueOf(dipilih.size()))));
            if (in.yesNo("Lanjutkan?")) return new Pilihan(jadwal, dipilih);
        }
    }

    /** Menambah snack berulang sampai pengguna selesai. */
    static void tambahSnack(Input in, KatalogService katalog,
                            BiFunction<Integer, Integer, PesananSnack> aksi /* idMenu, jumlah */) {
        while (in.yesNo("Tambah snack?")) {
            MenuSnack m = in.pilih("Menu snack:", katalog.getMenuSnack(),
                    x -> String.format("%-18s %-10s stok %d", x.getNamaSnack(), Format.rupiah(x.getHarga()), x.getStok()));
            if (m == null) return;
            int jumlah = in.integer("Jumlah");
            in.aman(() -> {
                PesananSnack ps = aksi.apply(m.getIdSnack(), jumlah);
                System.out.println("  + " + ps.getMenu().getNamaSnack() + " x" + ps.getJumlah() + " = " + Format.rupiah(ps.getSubtotal()));
            });
        }
    }

    static MetodePembayaran pilihMetode(Input in, boolean tampilkanTunai) {
        System.out.println("\nMetode pembayaran:\n  1. Non-tunai (transfer/QRIS/e-wallet)" + (tampilkanTunai ? "\n  2. Tunai" : "") + "\n  0. Batal");
        int n = in.integer("Pilih", 0, tampilkanTunai ? 2 : 1);
        return n == 1 ? new BayarNonTunai() : n == 2 ? new BayarTunai() : null;
    }

    static void cetak(List<String> hasil) {
        hasil.forEach(System.out::println);
        System.out.println("(Tiket juga tersimpan di folder tiket-output/)");
    }

}
