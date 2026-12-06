package id.sinarmart.core.model;

import id.sinarmart.common.model.MetodePembayaran;
import id.sinarmart.common.model.StatusRetur;
import id.sinarmart.common.model.StatusSync;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Retur {
    private long id;
    private String nomor;
    private long transaksiId;
    private String trxNomor;
    private long kasirId;
    private String kasirNama;
    private long shiftId;
    private String disetujuiOleh;
    private LocalDateTime waktu;
    private String alasan;
    private long totalRefund;
    private MetodePembayaran metodeRefund;
    private StatusRetur status = StatusRetur.MENUNGGU;
    private StatusSync syncStatus = StatusSync.MENUNGGU;
    private String idempotencyKey;
    private final List<DetailRetur> details = new ArrayList<>();

    public void hitungTotalRefund() {
        this.totalRefund = details.stream().mapToLong(DetailRetur::getRefund).sum();
    }

    public void setujui(String pemilik) {
        this.status = StatusRetur.DISETUJUI;
        this.disetujuiOleh = pemilik;
    }

    public void tolak(String pemilik) {
        this.status = StatusRetur.DITOLAK;
        this.disetujuiOleh = pemilik;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getNomor() { return nomor; }
    public void setNomor(String nomor) { this.nomor = nomor; }
    public long getTransaksiId() { return transaksiId; }
    public void setTransaksiId(long transaksiId) { this.transaksiId = transaksiId; }
    public String getTrxNomor() { return trxNomor; }
    public void setTrxNomor(String trxNomor) { this.trxNomor = trxNomor; }
    public long getKasirId() { return kasirId; }
    public void setKasirId(long kasirId) { this.kasirId = kasirId; }
    public String getKasirNama() { return kasirNama; }
    public void setKasirNama(String kasirNama) { this.kasirNama = kasirNama; }
    public long getShiftId() { return shiftId; }
    public void setShiftId(long shiftId) { this.shiftId = shiftId; }
    public String getDisetujuiOleh() { return disetujuiOleh; }
    public void setDisetujuiOleh(String disetujuiOleh) { this.disetujuiOleh = disetujuiOleh; }
    public LocalDateTime getWaktu() { return waktu; }
    public void setWaktu(LocalDateTime waktu) { this.waktu = waktu; }
    public String getAlasan() { return alasan; }
    public void setAlasan(String alasan) { this.alasan = alasan; }
    public long getTotalRefund() { return totalRefund; }
    public void setTotalRefund(long totalRefund) { this.totalRefund = totalRefund; }
    public MetodePembayaran getMetodeRefund() { return metodeRefund; }
    public void setMetodeRefund(MetodePembayaran metodeRefund) { this.metodeRefund = metodeRefund; }
    public StatusRetur getStatus() { return status; }
    public void setStatus(StatusRetur status) { this.status = status; }
    public StatusSync getSyncStatus() { return syncStatus; }
    public void setSyncStatus(StatusSync syncStatus) { this.syncStatus = syncStatus; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    public List<DetailRetur> getDetails() { return details; }
}
