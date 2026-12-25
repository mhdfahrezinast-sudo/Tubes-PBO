package com.bioskop.enums;

/** Aktor sistem (sesuai use case diagram). */
public enum Role {
    PELANGGAN("Pelanggan"),
    ADMINISTRATOR("Administrator"),
    KASIR("Kasir"),
    PETUGAS_MAKANAN("Petugas Makanan");

    private final String label;
    Role(String label) { this.label = label; }
    public String getLabel() { return label; }
}
