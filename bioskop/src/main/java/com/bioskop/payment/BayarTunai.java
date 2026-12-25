package com.bioskop.payment;

import java.math.BigDecimal;

public class BayarTunai implements MetodePembayaran {
    public static final String NAMA = "TUNAI";

    @Override public String getNama() { return NAMA; }

    @Override
    public boolean prosesBayar(BigDecimal jumlah) {
        return jumlah != null && jumlah.signum() > 0;   // uang diterima langsung oleh kasir
    }
}
