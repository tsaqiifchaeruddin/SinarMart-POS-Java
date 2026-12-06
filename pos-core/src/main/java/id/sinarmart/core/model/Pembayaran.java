package id.sinarmart.core.model;

import id.sinarmart.common.model.MetodePembayaran;
import id.sinarmart.common.model.StatusPembayaran;

import java.time.LocalDateTime;

public abstract class Pembayaran {
    private long id;
    private long transaksiId;
    private MetodePembayaran metode;
    private long nominal;
    private long total;
    private String referensi;
    private StatusPembayaran status = StatusPembayaran.PENDING;
    private LocalDateTime waktu;

    protected Pembayaran(MetodePembayaran metode) {
        this.metode = metode;
    }

    /** Memvalidasi nominal terhadap total transaksi; melempar exception bila tidak sah. */
    public abstract void validasi(long total);

    public abstract long getUangDiterima();

    public abstract long getKembalian();

    public boolean isLunas() {
        return status == StatusPembayaran.LUNAS;
    }

    public void lunas() {
        this.status = StatusPembayaran.LUNAS;
        if (this.waktu == null) {
            this.waktu = LocalDateTime.now();
        }
    }

    public void pending() {
        this.status = StatusPembayaran.PENDING;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getTransaksiId() { return transaksiId; }
    public void setTransaksiId(long transaksiId) { this.transaksiId = transaksiId; }
    public MetodePembayaran getMetode() { return metode; }
    public void setMetode(MetodePembayaran metode) { this.metode = metode; }
    public long getNominal() { return nominal; }
    public void setNominal(long nominal) { this.nominal = nominal; }
    public long getTotal() { return total; }
    public void setTotal(long total) { this.total = total; }
    public String getReferensi() { return referensi; }
    public void setReferensi(String referensi) { this.referensi = referensi; }
    public StatusPembayaran getStatus() { return status; }
    public void setStatus(StatusPembayaran status) { this.status = status; }
    public LocalDateTime getWaktu() { return waktu; }
    public void setWaktu(LocalDateTime waktu) { this.waktu = waktu; }
}
