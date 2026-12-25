package com.bioskop.model;

import java.util.Comparator;
import java.util.stream.Collectors;
import com.bioskop.enums.StatusBayar;
import com.bioskop.util.AppException;
import com.bioskop.service.AuthService;
import com.bioskop.service.PelangganService;
import com.bioskop.service.TiketService;
import com.bioskop.service.TiketPrinter;
import com.bioskop.enums.Role;

import java.util.ArrayList;
import java.util.List;

public class Pelanggan extends User {
    private int idPelanggan;
    private String noHp;
    private List<Pemesanan> daftarPesanan = new ArrayList<>();

    public Pelanggan() {}
    public Pelanggan(String nama, String email, String password, String noHp) {
        super(nama, email, password);
        this.noHp = noHp;
    }

    public int getIdPelanggan() { return idPelanggan; }
    public void setIdPelanggan(int idPelanggan) { this.idPelanggan = idPelanggan; }
    public String getNoHp() { return noHp; }
    public void setNoHp(String noHp) { this.noHp = noHp; }
    public List<Pemesanan> getDaftarPesanan() { return daftarPesanan; }
    public void setDaftarPesanan(List<Pemesanan> daftarPesanan) { this.daftarPesanan = daftarPesanan; }
    @Override public int getId() { return idPelanggan; }
    @Override public Role getRole() { return Role.PELANGGAN; }

    /** Mendaftarkan objek ini; password masih teks asli saat method ini dipanggil. */
    public boolean registrasiAkun() {
        Pelanggan p = new AuthService().registrasiAkun(nama, email, noHp, password);
        idPelanggan = p.idPelanggan;
        password = p.password;
        return true;
    }

    public Pemesanan pesanTiket(JadwalTayang j, List<Kursi> k) {
        return new PelangganService(this).pesanTiket(j.getIdJadwal(),
                k.stream().map(Kursi::getIdKursi).collect(Collectors.toList()));
    }

    /** Snack ditambahkan ke pesanan PENDING terbaru yang belum mengajukan pembayaran. */
    public PesananSnack beliSnack(MenuSnack m, int jumlah) {
        PelangganService svc = new PelangganService(this);
        Pemesanan aktif = svc.lihatRiwayatPesanan().stream()
                .filter(p -> p.getStatusBayar() == StatusBayar.PENDING && p.getMetodePembayaran() == null)
                .max(Comparator.comparingInt(Pemesanan::getIdPemesanan))
                .orElseThrow(() -> new AppException("Pesan tiket dulu sebelum membeli snack."));
        return svc.beliSnack(aktif.getIdPemesanan(), m.getIdSnack(), jumlah);
    }

    public List<Pemesanan> lihatRiwayatPesanan() { return new PelangganService(this).lihatRiwayatPesanan(); }

    public void cetakETiket(Tiket t) {
        new TiketService().cetakTiket(t.getIdTiket(), TiketPrinter.JENIS_ETIKET, idPelanggan);
    }
}
