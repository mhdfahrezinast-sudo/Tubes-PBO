package com.bioskop.service;

import com.bioskop.config.Database;
import com.bioskop.dao.*;
import com.bioskop.enums.StatusBayar;
import com.bioskop.model.*;
import com.bioskop.payment.BayarTunai;
import com.bioskop.payment.MetodePembayaran;
import com.bioskop.util.AppException;
import com.bioskop.util.Validator;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Logika inti pemesanan, dipakai bersama oleh pelanggan (online) dan kasir (offline).
 * Setiap operasi dijalankan dalam satu transaksi database dengan penguncian baris
 * (SELECT ... FOR UPDATE) agar aman bila beberapa orang memesan bersamaan.
 *
 * Alur status:  PENDING --(kasir verifikasi / terima tunai)--> LUNAS
 *               PENDING --(ditolak / dibatalkan / kadaluarsa)--> BATAL  (kursi & stok snack dikembalikan)
 */
public class PemesananService {
    /** id_pelanggan untuk pembeli offline tanpa akun (disiapkan di seed.sql). */
    public static final int ID_PELANGGAN_OFFLINE = 1;
    private static final int MAKS_SNACK_PER_ITEM = 20;
    private static final String KODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final PemesananDAO pemesananDAO = new PemesananDAO();
    private final TiketDAO tiketDAO = new TiketDAO();
    private final PesananSnackDAO snackDAO = new PesananSnackDAO();
    private final MenuSnackDAO menuDAO = new MenuSnackDAO();
    private final JadwalDAO jadwalDAO = new JadwalDAO();
    private final KursiDAO kursiDAO = new KursiDAO();
    private final PelangganDAO pelangganDAO = new PelangganDAO();

    // ------------------------------------------------------------------ membuat pemesanan

    /**
     * Memesan tiket. Status awal PENDING.
     * @param idKasir null untuk pesanan online; diisi bila kasir yang melayani (offline).
     */
    public Pemesanan buatPemesanan(int idPelanggan, Integer idKasir, int idJadwal, Collection<Integer> idKursi) {
        if (idKursi == null || idKursi.isEmpty()) throw new AppException("Pilih minimal satu kursi.");
        Set<Integer> kursiUnik = new LinkedHashSet<>(idKursi);
        int maks = Database.appInt("app.pemesanan.max.kursi", 10);
        if (kursiUnik.size() > maks) throw new AppException("Maksimal " + maks + " kursi per pemesanan.");

        return Database.tx(c -> {
            // Kunci jadwal PALING AWAL: pemesan lain pada jadwal yang sama menunggu sampai transaksi ini selesai.
            if (!jadwalDAO.lock(c, idJadwal)) throw new AppException("Jadwal tidak ditemukan.");
            batalkanKadaluarsa(c);
            JadwalTayang j = jadwalDAO.findById(c, idJadwal).orElseThrow(() -> new AppException("Jadwal tidak ditemukan."));
            if (!j.getWaktuMulai().isAfter(LocalDateTime.now()))
                throw new AppException("Jadwal ini sudah dimulai atau sudah lewat.");
            pelangganDAO.findById(c, idPelanggan).orElseThrow(() -> new AppException("Pelanggan tidak ditemukan."));

            List<Kursi> dipilih = new ArrayList<>();
            for (int id : kursiUnik) {
                Kursi k = kursiDAO.findById(c, id).orElseThrow(() -> new AppException("Kursi tidak ditemukan."));
                if (k.getIdStudio() != j.getStudio().getIdStudio())
                    throw new AppException("Kursi " + k.getKode() + " bukan milik " + j.getStudio().getNamaStudio() + ".");
                if (tiketDAO.kursiSudahDipesan(c, idJadwal, id))
                    throw new AppException("Kursi " + k.getKode() + " sudah dipesan orang lain.");
                dipilih.add(k);
            }

            BigDecimal total = j.getHargaTiket().multiply(BigDecimal.valueOf(dipilih.size()));
            int idPemesanan = pemesananDAO.insert(c, idPelanggan, idKasir, LocalDateTime.now(), total);
            for (Kursi k : dipilih) tiketDAO.insert(c, idPemesanan, idJadwal, k.getIdKursi(), buatKodeTiket());
            return muatLengkap(c, idPemesanan);
        });
    }

    /** Menambah pesanan snack ke pemesanan yang masih PENDING dan belum mengajukan pembayaran. */
    public PesananSnack tambahSnack(int idPemesanan, int idMenu, int jumlah, Integer idPelangganPemilik) {
        Validator.positive(jumlah, "Jumlah");
        if (jumlah > MAKS_SNACK_PER_ITEM) throw new AppException("Maksimal " + MAKS_SNACK_PER_ITEM + " per item snack.");

        Database.txRun(this::batalkanKadaluarsa);
        return Database.tx(c -> {
            Pemesanan p = kunciPemesanan(c, idPemesanan, idPelangganPemilik);
            pastikanBelumKadaluarsa(c, p);
            if (p.getStatusBayar() != StatusBayar.PENDING)
                throw new AppException("Snack hanya bisa ditambahkan pada pemesanan yang belum dibayar.");
            if (p.getMetodePembayaran() != null)
                throw new AppException("Pembayaran sudah diajukan, snack tidak dapat ditambahkan lagi.");

            MenuSnack m = menuDAO.findById(c, idMenu).orElseThrow(() -> new AppException("Menu snack tidak ditemukan."));
            if (!menuDAO.kurangiStok(c, idMenu, jumlah))
                throw new AppException("Stok " + m.getNamaSnack() + " tidak cukup (sisa " + m.getStok() + ").");

            BigDecimal subtotal = m.getHarga().multiply(BigDecimal.valueOf(jumlah));
            int idSnack = snackDAO.insert(c, idPemesanan, idMenu, jumlah, subtotal);
            pemesananDAO.tambahTotal(c, idPemesanan, subtotal);
            return snackDAO.findById(c, idSnack).orElseThrow();
        });
    }

    // ------------------------------------------------------------------ pembayaran

    /** Pembayaran online oleh pelanggan: hanya non-tunai, langsung LUNAS (simulasi), tanpa verifikasi kasir. */
    public Pemesanan ajukanPembayaran(int idPemesanan, int idPelanggan, MetodePembayaran metode) {
        if (!(metode instanceof com.bioskop.payment.BayarNonTunai))
            throw new AppException("Pemesanan online hanya bisa dibayar non-tunai.");
        Database.txRun(this::batalkanKadaluarsa);
        return Database.tx(c -> {
            Pemesanan p = kunciPemesanan(c, idPemesanan, idPelanggan);
            pastikanBelumKadaluarsa(c, p);
            pastikanPending(p);
            if (p.getMetodePembayaran() != null)
                throw new AppException("Pembayaran sudah diajukan dan menunggu verifikasi kasir.");
            p.setMetodePembayaran(metode);
            if (!p.bayar()) throw new AppException("Pembayaran ditolak oleh metode " + metode.getNama() + ".");
            pemesananDAO.updateMetode(c, idPemesanan, metode.getNama());
            pemesananDAO.updateStatus(c, idPemesanan, StatusBayar.LUNAS);
            return muatLengkap(c, idPemesanan);
        });
    }

    /** Kasir memverifikasi pembayaran yang sudah diajukan pelanggan: terima -> LUNAS, tolak -> BATAL. */
    public Pemesanan verifikasiPembayaran(int idPemesanan, int idKasir, boolean terima) {
        return Database.tx(c -> {
            Pemesanan p = kunciPemesanan(c, idPemesanan, null);
            pastikanPending(p);
            if (p.getMetodePembayaran() == null)
                throw new AppException("Pelanggan belum mengajukan pembayaran. Gunakan 'terima tunai' bila bayar langsung di kasir.");
            pemesananDAO.updateKasir(c, idPemesanan, idKasir);
            if (terima) pemesananDAO.updateStatus(c, idPemesanan, StatusBayar.LUNAS);
            else batalkanInternal(c, idPemesanan);
            return muatLengkap(c, idPemesanan);
        });
    }

    /** Kasir menerima uang tunai langsung (pesanan offline). Langsung LUNAS. */
    public Pemesanan terimaPembayaranTunai(int idPemesanan, int idKasir) {
        return Database.tx(c -> {
            Pemesanan p = kunciPemesanan(c, idPemesanan, null);
            pastikanPending(p);
            if (p.getIdKasir() == null)
                throw new AppException("Ini pesanan online, hanya bisa dibayar non-tunai oleh pelanggan.");
            if (p.getMetodePembayaran() != null && !(p.getMetodePembayaran() instanceof BayarTunai))
                throw new AppException("Pelanggan sudah memilih pembayaran non-tunai; gunakan verifikasi pembayaran.");
            p.setMetodePembayaran(new BayarTunai());
            if (!p.bayar()) throw new AppException("Pembayaran tunai ditolak.");
            pemesananDAO.updateMetode(c, idPemesanan, BayarTunai.NAMA);
            pemesananDAO.updateKasir(c, idPemesanan, idKasir);
            pemesananDAO.updateStatus(c, idPemesanan, StatusBayar.LUNAS);
            return muatLengkap(c, idPemesanan);
        });
    }

    // ------------------------------------------------------------------ pembatalan

    /**
     * Membatalkan pemesanan PENDING (kursi & stok snack dikembalikan).
     * @param idPelangganPemilik bila diisi (pelanggan): harus pemilik dan belum mengajukan pembayaran.
     *                           bila null (kasir): boleh membatalkan PENDING mana pun.
     */
    public Pemesanan batalkanPemesanan(int idPemesanan, Integer idPelangganPemilik) {
        return Database.tx(c -> {
            Pemesanan p = kunciPemesanan(c, idPemesanan, idPelangganPemilik);
            pastikanPending(p);
            if (idPelangganPemilik != null && p.getMetodePembayaran() != null)
                throw new AppException("Pembayaran sudah diajukan. Hubungi kasir untuk pembatalan.");
            batalkanInternal(c, idPemesanan);
            return muatLengkap(c, idPemesanan);
        });
    }

    public void batalkanKadaluarsa(Connection c) throws SQLException {
        int menit = Database.appInt("app.pemesanan.timeout.menit", 30);
        for (int id : pemesananDAO.findIdKadaluarsa(c, LocalDateTime.now().minusMinutes(menit))) {
            pemesananDAO.findByIdForUpdate(c, id).ifPresent(p -> {
                try {
                    if (p.getStatusBayar() == StatusBayar.PENDING && p.getMetodePembayaran() == null)
                        batalkanInternal(c, id);
                } catch (SQLException e) {
                    throw new AppException("Gagal membatalkan pesanan kadaluarsa #" + id + ": " + e.getMessage(), e);
                }
            });
        }
    }

    private void pastikanBelumKadaluarsa(Connection c, Pemesanan p) throws SQLException {
        if (p.getStatusBayar() != StatusBayar.PENDING || p.getMetodePembayaran() != null) return;
        int menit = Database.appInt("app.pemesanan.timeout.menit", 30);
        if (p.getTanggalPesan() != null && p.getTanggalPesan().plusMinutes(menit).isBefore(LocalDateTime.now())) {
            batalkanInternal(c, p.getIdPemesanan());
            throw new AppException("Pemesanan #" + p.getIdPemesanan() + " sudah kadaluarsa (batas " + menit + " menit) dan dibatalkan.");
        }
    }

    // ------------------------------------------------------------------ pembacaan

    public Pemesanan getPemesanan(int idPemesanan) {
        return Database.read(c -> muatLengkap(c, idPemesanan));
    }

    public List<Pemesanan> getRiwayat(int idPelanggan) {
        return Database.read(c -> {
            List<Pemesanan> list = pemesananDAO.findByPelanggan(c, idPelanggan);
            for (Pemesanan p : list) isiDetail(c, p);
            return list;
        });
    }

    public List<Pemesanan> getMenungguPembayaran() {
        return Database.read(c -> {
            List<Pemesanan> list = pemesananDAO.findByStatus(c, StatusBayar.PENDING);
            for (Pemesanan p : list) isiDetail(c, p);
            return list;
        });
    }

    // ------------------------------------------------------------------ helper internal

    private Pemesanan kunciPemesanan(Connection c, int id, Integer idPelangganPemilik) throws SQLException {
        Pemesanan p = pemesananDAO.findByIdForUpdate(c, id)
                .orElseThrow(() -> new AppException("Pemesanan #" + id + " tidak ditemukan."));
        if (idPelangganPemilik != null && p.getIdPelanggan() != idPelangganPemilik)
            throw new AppException("Pemesanan #" + id + " bukan milik Anda.");
        return p;
    }

    private void pastikanPending(Pemesanan p) {
        if (p.getStatusBayar() != StatusBayar.PENDING)
            throw new AppException("Pemesanan #" + p.getIdPemesanan() + " sudah berstatus " + p.getStatusBayar() + ".");
    }

    /** Set BATAL dan kembalikan stok snack. Tiket tetap ada sebagai riwayat, kursinya bebas karena status BATAL. */
    private void batalkanInternal(Connection c, int idPemesanan) throws SQLException {
        for (PesananSnack s : snackDAO.findByPemesanan(c, idPemesanan))
            menuDAO.tambahStok(c, s.getMenu().getIdSnack(), s.getJumlah());
        pemesananDAO.updateStatus(c, idPemesanan, StatusBayar.BATAL);
    }

    private Pemesanan muatLengkap(Connection c, int idPemesanan) throws SQLException {
        Pemesanan p = pemesananDAO.findById(c, idPemesanan)
                .orElseThrow(() -> new AppException("Pemesanan #" + idPemesanan + " tidak ditemukan."));
        isiDetail(c, p);
        return p;
    }

    private void isiDetail(Connection c, Pemesanan p) throws SQLException {
        p.setTiket(tiketDAO.findByPemesanan(c, p.getIdPemesanan()));
        p.setPesananSnack(snackDAO.findByPemesanan(c, p.getIdPemesanan()));
    }

    private static String buatKodeTiket() {
        StringBuilder sb = new StringBuilder("TKT-");
        for (int i = 0; i < 8; i++) sb.append(KODE_CHARS.charAt(RANDOM.nextInt(KODE_CHARS.length())));
        return sb.toString();
    }
}
