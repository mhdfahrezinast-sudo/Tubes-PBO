package com.bioskop.payment;

import com.bioskop.util.AppException;

public final class MetodePembayaranFactory {
    private MetodePembayaranFactory() {}

    /** @param nama nilai kolom metode_bayar (boleh null). */
    public static MetodePembayaran dari(String nama) {
        if (nama == null) return null;
        switch (nama.trim().toUpperCase()) {
            case BayarTunai.NAMA:    return new BayarTunai();
            case BayarNonTunai.NAMA: return new BayarNonTunai();
            default: throw new AppException("Metode pembayaran tidak dikenal: " + nama);
        }
    }
}
