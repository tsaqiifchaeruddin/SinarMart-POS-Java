package id.sinarmart.common.util;

import id.sinarmart.common.error.ValidationException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Utilitas uang. Semua nilai uang disimpan sebagai long rupiah (tanpa desimal). */
public final class Money {
    private static final DecimalFormat FORMAT;

    static {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        FORMAT = new DecimalFormat("#,##0", symbols);
    }

    private Money() {
    }

    public static String format(long value) {
        return FORMAT.format(value);
    }

    public static String rupiah(long value) {
        return "Rp" + format(value);
    }

    public static long parse(String text) {
        if (text == null || text.isBlank()) {
            throw new ValidationException("Nominal tidak boleh kosong.");
        }
        String cleaned = text.trim()
                .replace("Rp", "")
                .replace("rp", "")
                .replace(" ", "")
                .replace(".", "")
                .replace(",", "");
        if (cleaned.isEmpty()) {
            throw new ValidationException("Nominal tidak valid.");
        }
        try {
            long value = Long.parseLong(cleaned);
            if (value < 0) {
                throw new ValidationException("Nominal tidak boleh negatif.");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new ValidationException("Nominal harus berupa angka: " + text);
        }
    }

    public static long percent(long base, BigDecimal percent) {
        if (percent == null || percent.signum() <= 0) {
            return 0L;
        }
        return BigDecimal.valueOf(base)
                .multiply(percent)
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                .longValueExact();
    }

    public static long percent(long base, double percent) {
        return percent(base, BigDecimal.valueOf(percent));
    }

    public static BigDecimal decimal(String value) {
        try {
            return new BigDecimal(value.trim().replace(',', '.'));
        } catch (RuntimeException e) {
            throw new ValidationException("Angka desimal tidak valid: " + value);
        }
    }
}
