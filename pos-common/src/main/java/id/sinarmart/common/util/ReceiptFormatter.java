package id.sinarmart.common.util;

import id.sinarmart.common.dto.StrukData;
import id.sinarmart.common.dto.StrukItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Formatter struk 34 kolom, mengikuti contoh pada soal SAS.
 * Struk hanya dibangun dari snapshot data transaksi, bukan dari harga barang saat ini.
 */
public final class ReceiptFormatter {
    public static final int WIDTH = 34;

    private ReceiptFormatter() {
    }

    public static String render(StrukData data) {
        StringBuilder sb = new StringBuilder();
        if (data.salinan) {
            center(sb, "** SALINAN #" + Math.max(1, data.salinanKe) + " **");
            if (data.waktuCetak != null && !data.waktuCetak.isBlank()) {
                center(sb, "Dicetak: " + data.waktuCetak);
            }
        }
        center(sb, data.namaToko);
        for (String line : data.alamat) {
            for (String wrapped : wrap(line)) {
                center(sb, wrapped);
            }
        }
        sb.append("-".repeat(WIDTH)).append('\n');
        line(sb, "No   : " + data.nomor);
        line(sb, "Tgl  : " + data.tanggal);
        line(sb, "Kasir: " + data.kasir);
        sb.append("-".repeat(WIDTH)).append('\n');
        for (StrukItem item : data.items) {
            String name = item.nama == null ? "" : item.nama;
            String row = String.format(Locale.ROOT, "%-13.13s%3d x %7s %7s",
                    name, item.qty, Money.format(item.harga), Money.format(item.jumlah));
            sb.append(row).append('\n');
        }
        sb.append("-".repeat(WIDTH)).append('\n');
        money(sb, "Subtotal", data.subtotal);
        if (data.diskonOtomatis > 0) {
            money(sb, "Diskon 5%", -data.diskonOtomatis);
        }
        if (data.diskonManual > 0) {
            money(sb, "Diskon Pemilik", -data.diskonManual);
        }
        if (data.pajakNominal > 0) {
            money(sb, "Pajak " + trimPercent(data.pajakPersen) + "%", data.pajakNominal);
        }
        money(sb, "TOTAL", data.total);
        if ("TUNAI".equalsIgnoreCase(data.metode)) {
            money(sb, "Tunai", data.tunai);
            money(sb, "Kembali", data.kembali);
        } else {
            money(sb, data.metode == null ? "Non Tunai" : data.metode, data.total);
        }
        sb.append("-".repeat(WIDTH)).append('\n');
        for (String wrapped : wrap(data.footer == null ? "" : data.footer)) {
            center(sb, wrapped);
        }
        return sb.toString();
    }

    private static String trimPercent(double value) {
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static void line(StringBuilder sb, String text) {
        sb.append(truncate(text, WIDTH)).append('\n');
    }

    private static void center(StringBuilder sb, String text) {
        String value = truncate(text == null ? "" : text, WIDTH);
        int pad = Math.max(0, (WIDTH - value.length()) / 2);
        sb.append(" ".repeat(pad)).append(value).append('\n');
    }

    private static void money(StringBuilder sb, String label, long value) {
        String formatted = Money.format(value);
        String row = String.format(Locale.ROOT, "%-24s %9s", truncate(label, 24), formatted);
        sb.append(row).append('\n');
    }

    private static String truncate(String text, int width) {
        if (text == null) {
            return "";
        }
        if (text.length() <= width) {
            return text;
        }
        return text.substring(0, Math.max(0, width - 3)) + "...";
    }

    private static List<String> wrap(String text) {
        List<String> result = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return result;
        }
        String remaining = text.trim();
        while (remaining.length() > WIDTH) {
            int cut = remaining.lastIndexOf(' ', WIDTH);
            if (cut <= 0) {
                cut = WIDTH;
            }
            result.add(remaining.substring(0, cut).trim());
            remaining = remaining.substring(cut).trim();
        }
        if (!remaining.isEmpty()) {
            result.add(remaining);
        }
        return result;
    }
}
