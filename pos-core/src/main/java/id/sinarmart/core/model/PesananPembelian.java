package id.sinarmart.core.model;

import id.sinarmart.common.model.StatusPesanan;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class PesananPembelian {
    private long id;
    private String nomor;
    private long pemasokId;
    private String pemasokNama;
    private LocalDateTime tanggal;
    private StatusPesanan status = StatusPesanan.DRAFT;
    private long total;
    private final List<DetailPesanan> details = new ArrayList<>();

    public void hitungTotal() {
        this.total = details.stream().mapToLong(DetailPesanan::getSubtotal).sum();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getNomor() { return nomor; }
    public void setNomor(String nomor) { this.nomor = nomor; }
    public long getPemasokId() { return pemasokId; }
    public void setPemasokId(long pemasokId) { this.pemasokId = pemasokId; }
    public String getPemasokNama() { return pemasokNama; }
    public void setPemasokNama(String pemasokNama) { this.pemasokNama = pemasokNama; }
    public LocalDateTime getTanggal() { return tanggal; }
    public void setTanggal(LocalDateTime tanggal) { this.tanggal = tanggal; }
    public StatusPesanan getStatus() { return status; }
    public void setStatus(StatusPesanan status) { this.status = status; }
    public long getTotal() { return total; }
    public void setTotal(long total) { this.total = total; }
    public List<DetailPesanan> getDetails() { return details; }

    @Override
    public String toString() {
        return nomor + " - " + pemasokNama + " (" + status.name() + ")";
    }
}
