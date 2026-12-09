package id.sinarmart.core.util;

import id.sinarmart.common.util.TimeUtil;

import java.time.LocalDate;
import java.util.UUID;

public final class Ids {
    private Ids() {
    }

    public static String uuid() {
        return UUID.randomUUID().toString();
    }

    public static String trx(LocalDate date, long sequence) {
        return "TRX-" + TimeUtil.TOKEN_DATE.format(date) + "-" + String.format("%04d", sequence);
    }

    public static String retur(LocalDate date, long sequence) {
        return "RTR-" + TimeUtil.TOKEN_DATE.format(date) + "-" + String.format("%04d", sequence);
    }

    public static String pesanan(LocalDate date, long sequence) {
        return "PO-" + TimeUtil.TOKEN_DATE.format(date) + "-" + String.format("%04d", sequence);
    }

    public static String penerimaan(LocalDate date, long sequence) {
        return "RCV-" + TimeUtil.TOKEN_DATE.format(date) + "-" + String.format("%04d", sequence);
    }

    public static String returPemasok(LocalDate date, long sequence) {
        return "RTP-" + TimeUtil.TOKEN_DATE.format(date) + "-" + String.format("%04d", sequence);
    }
}
