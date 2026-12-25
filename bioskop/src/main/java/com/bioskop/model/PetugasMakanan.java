package com.bioskop.model;

import com.bioskop.service.PetugasMakananService;
import com.bioskop.enums.Role;

public class PetugasMakanan extends User {
    private int idPetugas;

    public PetugasMakanan() {}
    public PetugasMakanan(String nama, String email, String password) { super(nama, email, password); }

    public int getIdPetugas() { return idPetugas; }
    public void setIdPetugas(int idPetugas) { this.idPetugas = idPetugas; }
    @Override public int getId() { return idPetugas; }
    @Override public Role getRole() { return Role.PETUGAS_MAKANAN; }

    public void prosesPesananSnack(PesananSnack ps) {
        PesananSnack baru = new PetugasMakananService(this).prosesPesananSnack(ps.getIdPesananSnack());
        ps.ubahStatus(baru.getStatus());
    }

    public void kelolaMenuSnack() { ((DashboardPetugas) dashboard).menuSnack(); }
}
