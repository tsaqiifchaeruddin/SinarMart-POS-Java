package id.sinarmart.core.model;

public class DetailPesanan {
    private long id;
    private long pesananId;
    private long barangId;
    private String kodeBarang;
    private String namaBarang;
    private int qty;
    private long hargaBeli;
    private long subtotal;

    public long getSubtotal() { return subtotal; }
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getPesananId() { return pesananId; }
    public void setPesananId(long pesananId) { this.pesananId = pesananId; }
    public long getBarangId() { return barangId; }
    public void setBarangId(long barangId) { this.barangId = barangId; }
    public String getKodeBarang() { return kodeBarang; }
    public void setKodeBarang(String kodeBarang) { this.kodeBarang = kodeBarang; }
    public String getNamaBarang() { return namaBarang; }
    public void setNamaBarang(String namaBarang) { this.namaBarang = namaBarang; }
    public int getQty() { return qty; }
    public void setQty(int qty) { this.qty = qty; hitung(); }
    public long getHargaBeli() { return hargaBeli; }
    public void setHargaBeli(long hargaBeli) { this.hargaBeli = hargaBeli; hitung(); }
    public void setSubtotal(long subtotal) { this.subtotal = subtotal; }
    private void hitung() { this.subtotal = hargaBeli * qty; }
}
