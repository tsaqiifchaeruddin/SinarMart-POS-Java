package id.sinarmart.core.model;

import id.sinarmart.common.model.TipePembayaranPemasok;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class PembayaranPemasok {
    private long id;
    private long penerimaanId;
    private TipePembayaranPemasok tipe;
    private long jumlah;
    private LocalDate jatuhTempo;
    private String status;
    private LocalDateTime waktu;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getPenerimaanId() { return penerimaanId; }
    public void setPenerimaanId(long penerimaanId) { this.penerimaanId = penerimaanId; }
    public TipePembayaranPemasok getTipe() { return tipe; }
    public void setTipe(TipePembayaranPemasok tipe) { this.tipe = tipe; }
    public long getJumlah() { return jumlah; }
    public void setJumlah(long jumlah) { this.jumlah = jumlah; }
    public LocalDate getJatuhTempo() { return jatuhTempo; }
    public void setJatuhTempo(LocalDate jatuhTempo) { this.jatuhTempo = jatuhTempo; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getWaktu() { return waktu; }
    public void setWaktu(LocalDateTime waktu) { this.waktu = waktu; }
}
