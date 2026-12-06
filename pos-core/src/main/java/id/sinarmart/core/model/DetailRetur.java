package id.sinarmart.core.model;

import id.sinarmart.common.model.KondisiBarang;

public class DetailRetur {
    private long id;
    private long returId;
    private long barangId;
    private String kodeBarang;
    private String namaBarang;
    private int qty;
    private KondisiBarang kondisi;
    private long hargaJual;
    private long hargaBeli;
    private long refund;

    public DetailRetur() {
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getReturId() { return returId; }
    public void setReturId(long returId) { this.returId = returId; }
    public long getBarangId() { return barangId; }
    public void setBarangId(long barangId) { this.barangId = barangId; }
    public String getKodeBarang() { return kodeBarang; }
    public void setKodeBarang(String kodeBarang) { this.kodeBarang = kodeBarang; }
    public String getNamaBarang() { return namaBarang; }
    public void setNamaBarang(String namaBarang) { this.namaBarang = namaBarang; }
    public int getQty() { return qty; }
    public void setQty(int qty) { this.qty = qty; }
    public KondisiBarang getKondisi() { return kondisi; }
    public void setKondisi(KondisiBarang kondisi) { this.kondisi = kondisi; }
    public long getHargaJual() { return hargaJual; }
    public void setHargaJual(long hargaJual) { this.hargaJual = hargaJual; }
    public long getHargaBeli() { return hargaBeli; }
    public void setHargaBeli(long hargaBeli) { this.hargaBeli = hargaBeli; }
    public long getRefund() { return refund; }
    public void setRefund(long refund) { this.refund = refund; }
}
