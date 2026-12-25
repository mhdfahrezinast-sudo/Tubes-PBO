package com.bioskop.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class LaporanPenjualan {
    private final LocalDate dari;
    private final LocalDate sampai;
    private final List<LaporanHarian> harian;
    private final List<LaporanFilm> perFilm;

    public LaporanPenjualan(LocalDate dari, LocalDate sampai, List<LaporanHarian> harian, List<LaporanFilm> perFilm) {
        this.dari = dari; this.sampai = sampai; this.harian = harian; this.perFilm = perFilm;
    }

    public BigDecimal getTotalPendapatan() {
        return harian.stream().map(LaporanHarian::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    public BigDecimal getTotalPendapatanTiket() {
        return harian.stream().map(LaporanHarian::getPendapatanTiket).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    public BigDecimal getTotalPendapatanSnack() {
        return harian.stream().map(LaporanHarian::getPendapatanSnack).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    public int getTotalTiket() { return harian.stream().mapToInt(LaporanHarian::getJumlahTiket).sum(); }
    public int getTotalPemesanan() { return harian.stream().mapToInt(LaporanHarian::getJumlahPemesanan).sum(); }

    public LocalDate getDari() { return dari; }
    public LocalDate getSampai() { return sampai; }
    public List<LaporanHarian> getHarian() { return harian; }
    public List<LaporanFilm> getPerFilm() { return perFilm; }
}
