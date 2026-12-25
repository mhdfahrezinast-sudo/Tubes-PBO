package com.bioskop.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Format tampilan (Rupiah, tanggal, jam) dalam bahasa Indonesia. */
public final class Format {
    private static final Locale ID = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter TANGGAL = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", ID);
    private static final DateTimeFormatter TANGGAL_PENDEK = DateTimeFormatter.ofPattern("dd-MM-yyyy", ID);
    private static final DateTimeFormatter JAM = DateTimeFormatter.ofPattern("HH:mm", ID);
    private static final DateTimeFormatter WAKTU = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm", ID);

    private Format() {}

    public static String rupiah(BigDecimal nilai) {
        if (nilai == null) return "-";
        return "Rp " + NumberFormat.getIntegerInstance(ID).format(nilai.setScale(0, java.math.RoundingMode.HALF_UP));
    }
    public static String tanggal(LocalDate d) { return d == null ? "-" : TANGGAL.format(d); }
    public static String tanggalPendek(LocalDate d) { return d == null ? "-" : TANGGAL_PENDEK.format(d); }
    public static String jam(LocalTime t) { return t == null ? "-" : JAM.format(t); }
    public static String waktu(LocalDateTime t) { return t == null ? "-" : WAKTU.format(t); }
}
