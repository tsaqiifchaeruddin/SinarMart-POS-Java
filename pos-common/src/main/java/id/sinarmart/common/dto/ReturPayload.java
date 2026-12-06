package id.sinarmart.common.dto;

import java.util.ArrayList;
import java.util.List;

public class ReturPayload {
    public String idempotencyKey;
    public String nomor;
    public String trxNomor;
    public long waktu;
    public String alasan;
    public String kasirNama;
    public String disetujuiOleh;
    public long totalRefund;
    public String metodeRefund;
    public List<ReturDetailPayload> details = new ArrayList<>();
}
