package id.sinarmart.core.model;

import id.sinarmart.common.error.ImmutableTransactionException;
import id.sinarmart.common.error.ValidationException;
import id.sinarmart.common.model.StatusPembayaran;
import id.sinarmart.common.model.StatusSync;
import id.sinarmart.common.util.Money;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Transaksi {
    public static final long BATAS_DISKON = 100_000L;
    public static final double PERSEN_DISKON = 5.0;

    private long id;
    private String nomor;
    private long shiftId;
    private long kasirId;
    private String kasirNama;
    private LocalDateTime waktu;
    private long subtotal;
    private long diskonOtomatis;
    private long diskonManual;
    private String diskonManualOleh;
    private String diskonManualAlasan;
    private double pajakPersen;
    private long pajakNominal;
    private long total;
    private StatusPembayaran statusBayar = StatusPembayaran.PENDING;
    private StatusSync syncStatus = StatusSync.MENUNGGU;
    private String idempotencyKey;
    private final List<DetailTransaksi> details = new ArrayList<>();
    private Pembayaran pembayaran;

    public void pastikanBisaDiubah() {
        if (statusBayar == StatusPembayaran.LUNAS) {
            throw new ImmutableTransactionException(
                    "Transaksi " + nomor + " sudah lunas. Perubahan hanya melalui retur.");
        }
    }

    public void tambahBarang(Barang barang, int qty) {
        pastikanBisaDiubah();
        if (qty <= 0) {
            throw new ValidationException("Jumlah harus lebih dari 0.");
        }
        DetailTransaksi existing = cariDetail(barang.getId());
        int totalQty = qty + (existing == null ? 0 : existing.getQty());
        barang.cekStok(totalQty);
        if (existing == null) {
            details.add(new DetailTransaksi(barang, qty));
        } else {
            existing.setQty(totalQty);
        }
        hitungSubtotal();
    }

    public void ubahQty(long barangId, int qty, Barang barang) {
        pastikanBisaDiubah();
        DetailTransaksi detail = cariDetail(barangId);
        if (detail == null) {
            throw new ValidationException("Barang tidak ada di keranjang.");
        }
        if (qty <= 0) {
            details.remove(detail);
        } else {
            barang.cekStok(qty);
            detail.setQty(qty);
        }
        hitungSubtotal();
    }

    public void batalkanItem(long barangId) {
        pastikanBisaDiubah();
        details.removeIf(d -> d.getBarangId() == barangId);
        hitungSubtotal();
    }

    public DetailTransaksi cariDetail(long barangId) {
        return details.stream().filter(d -> d.getBarangId() == barangId).findFirst().orElse(null);
    }

    public void hitungSubtotal() {
        this.subtotal = details.stream().mapToLong(DetailTransaksi::getSubtotal).sum();
    }

    public long hitungDiskonOtomatis() {
        return subtotal > BATAS_DISKON ? Money.percent(subtotal, PERSEN_DISKON) : 0L;
    }

    /**
     * Subtotal -> diskon otomatis 5% (jika subtotal > 100.000) -> diskon manual pemilik -> pajak.
     * Diskon manual dan pajak tidak boleh negatif.
     */
    public void hitungTotal(double pajakPersen, long diskonManual) {
        hitungSubtotal();
        this.diskonOtomatis = hitungDiskonOtomatis();
        if (diskonManual < 0) {
            throw new ValidationException("Diskon manual tidak boleh negatif.");
        }
        long maxDiskon = subtotal - diskonOtomatis;
        if (diskonManual > maxDiskon) {
            throw new ValidationException("Diskon manual melebihi nilai belanja.");
        }
        this.diskonManual = diskonManual;
        this.pajakPersen = Math.max(0, pajakPersen);
        long dasarPajak = subtotal - diskonOtomatis - diskonManual;
        this.pajakNominal = Money.percent(dasarPajak, this.pajakPersen);
        this.total = dasarPajak + pajakNominal;
    }

    public void lunasi(Pembayaran pembayaran, double pajakPersen, long diskonManual) {
        pastikanBisaDiubah();
        if (details.isEmpty()) {
            throw new ValidationException("Keranjang masih kosong.");
        }
        hitungTotal(pajakPersen, diskonManual);
        pembayaran.validasi(total);
        this.pembayaran = pembayaran;
        this.statusBayar = StatusPembayaran.LUNAS;
    }

    public long getTotalQty() {
        return details.stream().mapToLong(DetailTransaksi::getQty).sum();
    }

    public long getTotalModal() {
        return details.stream().mapToLong(d -> d.getHargaBeli() * d.getQty()).sum();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getNomor() { return nomor; }
    public void setNomor(String nomor) { this.nomor = nomor; }
    public long getShiftId() { return shiftId; }
    public void setShiftId(long shiftId) { this.shiftId = shiftId; }
    public long getKasirId() { return kasirId; }
    public void setKasirId(long kasirId) { this.kasirId = kasirId; }
    public String getKasirNama() { return kasirNama; }
    public void setKasirNama(String kasirNama) { this.kasirNama = kasirNama; }
    public LocalDateTime getWaktu() { return waktu; }
    public void setWaktu(LocalDateTime waktu) { this.waktu = waktu; }
    public long getSubtotal() { return subtotal; }
    public void setSubtotal(long subtotal) { this.subtotal = subtotal; }
    public long getDiskonOtomatis() { return diskonOtomatis; }
    public void setDiskonOtomatis(long diskonOtomatis) { this.diskonOtomatis = diskonOtomatis; }
    public long getDiskonManual() { return diskonManual; }
    public void setDiskonManual(long diskonManual) { this.diskonManual = diskonManual; }
    public String getDiskonManualOleh() { return diskonManualOleh; }
    public void setDiskonManualOleh(String diskonManualOleh) { this.diskonManualOleh = diskonManualOleh; }
    public String getDiskonManualAlasan() { return diskonManualAlasan; }
    public void setDiskonManualAlasan(String diskonManualAlasan) { this.diskonManualAlasan = diskonManualAlasan; }
    public double getPajakPersen() { return pajakPersen; }
    public void setPajakPersen(double pajakPersen) { this.pajakPersen = pajakPersen; }
    public long getPajakNominal() { return pajakNominal; }
    public void setPajakNominal(long pajakNominal) { this.pajakNominal = pajakNominal; }
    public long getTotal() { return total; }
    public void setTotal(long total) { this.total = total; }
    public StatusPembayaran getStatusBayar() { return statusBayar; }
    public void setStatusBayar(StatusPembayaran statusBayar) { this.statusBayar = statusBayar; }
    public StatusSync getSyncStatus() { return syncStatus; }
    public void setSyncStatus(StatusSync syncStatus) { this.syncStatus = syncStatus; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    public List<DetailTransaksi> getDetails() { return details; }
    public Pembayaran getPembayaran() { return pembayaran; }
    public void setPembayaran(Pembayaran pembayaran) { this.pembayaran = pembayaran; }
    public boolean isLunas() { return statusBayar == StatusPembayaran.LUNAS; }
}
