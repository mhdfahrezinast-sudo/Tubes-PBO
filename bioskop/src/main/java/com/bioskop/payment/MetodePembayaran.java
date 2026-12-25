package com.bioskop.payment;

import java.math.BigDecimal;

/** Strategi pembayaran (interface pada class diagram). */
public interface MetodePembayaran {
    /** Nama yang disimpan di kolom pemesanan.metode_bayar. */
    String getNama();

    /** Memproses pembayaran sejumlah {@code jumlah}. true = diterima. */
    boolean prosesBayar(BigDecimal jumlah);
}
