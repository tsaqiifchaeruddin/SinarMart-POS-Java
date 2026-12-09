package id.sinarmart.core.model;

import id.sinarmart.common.model.StatusReturPemasok;

import java.time.LocalDateTime;

/** Satu baris barang cacat dari penerimaan yang harus diganti pemasok. */
public class ReturPemasok {
    private long id;
    private String nomor;
    private long penerimaanId;
    private String penerimaanNomor;
    private long detailPenerimaanId;
    private long pemasokId;
    private String pemasokNama;
    private long barangId;
    private String kodeBarang;
    private String namaBarang;
    private int qty;
    private long hargaBeli;
    private StatusReturPemasok status = StatusReturPemasok.MENUNGGU;
    private String alasan;
    private LocalDateTime waktu;
    private String diterimaOleh;
    private LocalDateTime waktuDiterima;
    private String catatan;

    public long getNilai() {
        return hargaBeli * qty;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getNomor() { return nomor; }
    public void setNomor(String nomor) { this.nomor = nomor; }
    public long getPenerimaanId() { return penerimaanId; }
    public void setPenerimaanId(long penerimaanId) { this.penerimaanId = penerimaanId; }
    public String getPenerimaanNomor() { return penerimaanNomor; }
    public void setPenerimaanNomor(String penerimaanNomor) { this.penerimaanNomor = penerimaanNomor; }
    public long getDetailPenerimaanId() { return detailPenerimaanId; }
    public void setDetailPenerimaanId(long detailPenerimaanId) { this.detailPenerimaanId = detailPenerimaanId; }
    public long getPemasokId() { return pemasokId; }
    public void setPemasokId(long pemasokId) { this.pemasokId = pemasokId; }
    public String getPemasokNama() { return pemasokNama; }
    public void setPemasokNama(String pemasokNama) { this.pemasokNama = pemasokNama; }
    public long getBarangId() { return barangId; }
    public void setBarangId(long barangId) { this.barangId = barangId; }
    public String getKodeBarang() { return kodeBarang; }
    public void setKodeBarang(String kodeBarang) { this.kodeBarang = kodeBarang; }
    public String getNamaBarang() { return namaBarang; }
    public void setNamaBarang(String namaBarang) { this.namaBarang = namaBarang; }
    public int getQty() { return qty; }
    public void setQty(int qty) { this.qty = qty; }
    public long getHargaBeli() { return hargaBeli; }
    public void setHargaBeli(long hargaBeli) { this.hargaBeli = hargaBeli; }
    public StatusReturPemasok getStatus() { return status; }
    public void setStatus(StatusReturPemasok status) { this.status = status; }
    public String getAlasan() { return alasan; }
    public void setAlasan(String alasan) { this.alasan = alasan; }
    public LocalDateTime getWaktu() { return waktu; }
    public void setWaktu(LocalDateTime waktu) { this.waktu = waktu; }
    public String getDiterimaOleh() { return diterimaOleh; }
    public void setDiterimaOleh(String diterimaOleh) { this.diterimaOleh = diterimaOleh; }
    public LocalDateTime getWaktuDiterima() { return waktuDiterima; }
    public void setWaktuDiterima(LocalDateTime waktuDiterima) { this.waktuDiterima = waktuDiterima; }
    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }

    @Override
    public String toString() {
        return nomor + " - " + namaBarang + " x" + qty + " (" + status.name() + ")";
    }
}
