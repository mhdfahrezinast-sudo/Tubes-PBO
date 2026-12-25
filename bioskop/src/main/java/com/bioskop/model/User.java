package com.bioskop.model;

import com.bioskop.enums.Role;
import com.bioskop.util.PasswordUtil;

/** Kelas abstrak induk semua aktor. Field {@code password} berisi HASH, bukan teks asli. */
public abstract class User {
    protected String nama;
    protected String email;
    protected String password;

    protected User() {}

    protected User(String nama, String email, String password) {
        this.nama = nama;
        this.email = email;
        this.password = password;
    }

    public abstract int getId();
    public abstract Role getRole();

    /** Memeriksa kredensial terhadap objek user ini (email + password). */
    public boolean login(String email, String password) {
        return this.email != null && this.email.equalsIgnoreCase(email)
                && PasswordUtil.verify(password, this.password);
    }

    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    @Override public String toString() { return nama + " <" + email + ">"; }

    protected Dashboard dashboard;
    public void setDashboard(Dashboard dashboard) { this.dashboard = dashboard; }
    public void tampilkanDashboard() { dashboard.tampilkan(); }
    public void logout() { com.bioskop.service.SessionManager.clear(); }
}
