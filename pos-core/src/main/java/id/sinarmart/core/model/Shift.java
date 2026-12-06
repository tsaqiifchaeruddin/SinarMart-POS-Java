package id.sinarmart.core.model;

import id.sinarmart.common.error.ShiftException;
import id.sinarmart.common.model.StatusShift;
import id.sinarmart.common.util.Money;

import java.time.LocalDateTime;

public class Shift {
    private long id;
    private long kasirId;
    private String kasirNama;
    private LocalDateTime waktuBuka;
    private LocalDateTime waktuTutup;
    private long modalAwal;
    private long totalTunai;
    private long totalNonTunai;
    private long totalRefundTunai;
    private long totalAmbilKas;
    private long totalSetorKas;
    private int jumlahTransaksi;
    private long uangFisik;
    private long selisih;
    private StatusShift status = StatusShift.BUKA;
    private String catatan;

    public long uangSeharusnya() {
        return modalAwal + totalTunai - totalRefundTunai - totalAmbilKas + totalSetorKas;
    }

    public long hitungSelisih(long uangFisik) {
        return uangFisik - uangSeharusnya();
    }

    public void tutup(long uangFisik, String catatan) {
        if (status == StatusShift.TUTUP) {
            throw new ShiftException("Shift ini sudah ditutup dan tidak dapat diubah.");
        }
        if (uangFisik < 0) {
            throw new ShiftException("Uang fisik tidak boleh negatif.");
        }
        this.uangFisik = uangFisik;
        this.selisih = hitungSelisih(uangFisik);
        this.catatan = catatan;
        this.waktuTutup = LocalDateTime.now();
        this.status = StatusShift.TUTUP;
    }

    public String ringkasanSelisih() {
        if (selisih == 0) {
            return "Kas sesuai.";
        }
        return (selisih > 0 ? "Surplus " : "Selisih kurang ") + Money.rupiah(Math.abs(selisih));
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getKasirId() { return kasirId; }
    public void setKasirId(long kasirId) { this.kasirId = kasirId; }
    public String getKasirNama() { return kasirNama; }
    public void setKasirNama(String kasirNama) { this.kasirNama = kasirNama; }
    public LocalDateTime getWaktuBuka() { return waktuBuka; }
    public void setWaktuBuka(LocalDateTime waktuBuka) { this.waktuBuka = waktuBuka; }
    public LocalDateTime getWaktuTutup() { return waktuTutup; }
    public void setWaktuTutup(LocalDateTime waktuTutup) { this.waktuTutup = waktuTutup; }
    public long getModalAwal() { return modalAwal; }
    public void setModalAwal(long modalAwal) { this.modalAwal = modalAwal; }
    public long getTotalTunai() { return totalTunai; }
    public void setTotalTunai(long totalTunai) { this.totalTunai = totalTunai; }
    public long getTotalNonTunai() { return totalNonTunai; }
    public void setTotalNonTunai(long totalNonTunai) { this.totalNonTunai = totalNonTunai; }
    public long getTotalRefundTunai() { return totalRefundTunai; }
    public void setTotalRefundTunai(long totalRefundTunai) { this.totalRefundTunai = totalRefundTunai; }
    public long getTotalAmbilKas() { return totalAmbilKas; }
    public void setTotalAmbilKas(long totalAmbilKas) { this.totalAmbilKas = totalAmbilKas; }
    public long getTotalSetorKas() { return totalSetorKas; }
    public void setTotalSetorKas(long totalSetorKas) { this.totalSetorKas = totalSetorKas; }
    public int getJumlahTransaksi() { return jumlahTransaksi; }
    public void setJumlahTransaksi(int jumlahTransaksi) { this.jumlahTransaksi = jumlahTransaksi; }
    public long getUangFisik() { return uangFisik; }
    public void setUangFisik(long uangFisik) { this.uangFisik = uangFisik; }
    public long getSelisih() { return selisih; }
    public void setSelisih(long selisih) { this.selisih = selisih; }
    public StatusShift getStatus() { return status; }
    public void setStatus(StatusShift status) { this.status = status; }
    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }
    public boolean isBuka() { return status == StatusShift.BUKA; }
}
