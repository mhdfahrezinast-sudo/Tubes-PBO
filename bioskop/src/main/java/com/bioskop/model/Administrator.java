package com.bioskop.model;

import java.util.List;
import java.time.YearMonth;
import com.bioskop.service.AdministratorService;
import com.bioskop.enums.Role;

public class Administrator extends User {
    private int idAdmin;

    public Administrator() {}
    public Administrator(String nama, String email, String password) { super(nama, email, password); }

    public int getIdAdmin() { return idAdmin; }
    public void setIdAdmin(int idAdmin) { this.idAdmin = idAdmin; }
    @Override public int getId() { return idAdmin; }
    @Override public Role getRole() { return Role.ADMINISTRATOR; }

    public void kelolaDaerahCabang() { ((DashboardAdmin) dashboard).daerahCabang(); }
    public void kelolaFilm() { ((DashboardAdmin) dashboard).film(); }
    public void kelolaJadwalStudio() { ((DashboardAdmin) dashboard).jadwalStudio(); }
    public void kelolaHargaTiket() { ((DashboardAdmin) dashboard).hargaTiket(); }

    /** @param periode bulan dalam format yyyy-MM, mis. "2026-12". */
    public List<LaporanHarian> lihatLaporanPenjualan(String periode) {
        YearMonth bulan = YearMonth.parse(periode);
        return new AdministratorService(this).lihatLaporanPenjualan(bulan.atDay(1), bulan.atEndOfMonth()).getHarian();
    }
}
