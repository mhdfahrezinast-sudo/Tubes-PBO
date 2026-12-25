package com.bioskop.util;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/** Validasi input sederhana. Melempar AppException dengan pesan yang siap ditampilkan. */
public final class Validator {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern HP = Pattern.compile("^[0-9+]{8,20}$");

    private Validator() {}

    public static String notBlank(String value, String field) {
        if (value == null || value.trim().isEmpty()) throw new AppException(field + " tidak boleh kosong.");
        return value.trim();
    }

    public static String email(String value) {
        String v = notBlank(value, "Email");
        if (!EMAIL.matcher(v).matches()) throw new AppException("Format email tidak valid.");
        return v.toLowerCase();
    }

    public static String password(String value) {
        if (value == null || value.length() < 6) throw new AppException("Password minimal 6 karakter.");
        return value;
    }

    public static String noHpOptional(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        String v = value.trim();
        if (!HP.matcher(v).matches()) throw new AppException("No. HP hanya boleh angka (8-20 digit).");
        return v;
    }

    public static int positive(int value, String field) {
        if (value <= 0) throw new AppException(field + " harus lebih dari 0.");
        return value;
    }

    public static BigDecimal positive(BigDecimal value, String field) {
        if (value == null || value.signum() <= 0) throw new AppException(field + " harus lebih dari 0.");
        return value;
    }

    public static BigDecimal nonNegative(BigDecimal value, String field) {
        if (value == null || value.signum() < 0) throw new AppException(field + " tidak boleh negatif.");
        return value;
    }
}
