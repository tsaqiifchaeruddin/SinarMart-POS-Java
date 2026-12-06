package id.sinarmart.common.dto;

import java.util.ArrayList;
import java.util.List;

public class TransaksiPayload {
    public String idempotencyKey;
    public String nomor;
    public long waktu;
    public String kasirNama;
    public long shiftId;
    public long subtotal;
    public long diskonOtomatis;
    public long diskonManual;
    public double pajakPersen;
    public long pajakNominal;
    public long total;
    public String statusBayar;
    public List<DetailPayload> details = new ArrayList<>();
    public PembayaranPayload pembayaran;
}
