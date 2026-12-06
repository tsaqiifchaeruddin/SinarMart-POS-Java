package id.sinarmart.core.model;

import id.sinarmart.common.model.StatusPenerimaan;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class PenerimaanBarang {
    private long id;
    private String nomor;
    private long pesananId;
    private long pemasokId;
    private String pemasokNama;
    private String faktur;
    private LocalDateTime tanggal;
    private StatusPenerimaan status = StatusPenerimaan.MENUNGGU;
    private String disetujuiOleh;
    private LocalDateTime waktuApprove;
    private String catatan;
    private final List<DetailPenerimaan> details = new ArrayList<>();

    public long totalDiterima() {
        return details.stream().mapToLong(DetailPenerimaan::getSubtotal).sum();
    }

    public boolean adaKetidaksesuaian() {
        return details.stream().anyMatch(d -> d.getQtyBaik() != d.getQtyFaktur() || d.getQtyRusak() > 0);
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getNomor() { return nomor; }
    public void setNomor(String nomor) { this.nomor = nomor; }
    public long getPesananId() { return pesananId; }
    public void setPesananId(long pesananId) { this.pesananId = pesananId; }
    public long getPemasokId() { return pemasokId; }
    public void setPemasokId(long pemasokId) { this.pemasokId = pemasokId; }
    public String getPemasokNama() { return pemasokNama; }
    public void setPemasokNama(String pemasokNama) { this.pemasokNama = pemasokNama; }
    public String getFaktur() { return faktur; }
    public void setFaktur(String faktur) { this.faktur = faktur; }
    public LocalDateTime getTanggal() { return tanggal; }
    public void setTanggal(LocalDateTime tanggal) { this.tanggal = tanggal; }
    public StatusPenerimaan getStatus() { return status; }
    public void setStatus(StatusPenerimaan status) { this.status = status; }
    public String getDisetujuiOleh() { return disetujuiOleh; }
    public void setDisetujuiOleh(String disetujuiOleh) { this.disetujuiOleh = disetujuiOleh; }
    public LocalDateTime getWaktuApprove() { return waktuApprove; }
    public void setWaktuApprove(LocalDateTime waktuApprove) { this.waktuApprove = waktuApprove; }
    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }
    public List<DetailPenerimaan> getDetails() { return details; }

    @Override
    public String toString() {
        return nomor + " - " + pemasokNama + " (" + status.name() + ")";
    }
}
