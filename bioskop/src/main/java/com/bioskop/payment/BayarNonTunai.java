package com.bioskop.payment;

import java.math.BigDecimal;

/**
 * Pembayaran non-tunai (transfer / QRIS / e-wallet).
 * Saat ini hanya simulasi; sambungkan ke payment gateway di dalam prosesBayar() bila dibutuhkan.
 */
public class BayarNonTunai implements MetodePembayaran {
    public static final String NAMA = "NON_TUNAI";

    @Override public String getNama() { return NAMA; }

    @Override
    public boolean prosesBayar(BigDecimal jumlah) {
        return jumlah != null && jumlah.signum() > 0;
    }
}
