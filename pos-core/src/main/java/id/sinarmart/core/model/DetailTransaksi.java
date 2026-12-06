package id.sinarmart.core.model;

public class DetailTransaksi {
    private long id;
    private long transaksiId;
    private long barangId;
    private String kodeBarang;
    private String namaBarang;
    private int qty;
    private long hargaJual;
    private long hargaBeli;
    private long subtotal;

    public DetailTransaksi() {
    }

    public DetailTransaksi(Barang barang, int qty) {
        this.barangId = barang.getId();
        this.kodeBarang = barang.getKode();
        this.namaBarang = barang.getNama();
        this.qty = qty;
        this.hargaJual = barang.getHargaJual();
        this.hargaBeli = barang.getHargaBeli();
        this.subtotal = hargaJual * qty;
    }

    public void hitungSubtotal() {
        this.subtotal = hargaJual * qty;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getTransaksiId() { return transaksiId; }
    public void setTransaksiId(long transaksiId) { this.transaksiId = transaksiId; }
    public long getBarangId() { return barangId; }
    public void setBarangId(long barangId) { this.barangId = barangId; }
    public String getKodeBarang() { return kodeBarang; }
    public void setKodeBarang(String kodeBarang) { this.kodeBarang = kodeBarang; }
    public String getNamaBarang() { return namaBarang; }
    public void setNamaBarang(String namaBarang) { this.namaBarang = namaBarang; }
    public int getQty() { return qty; }
    public void setQty(int qty) { this.qty = qty; hitungSubtotal(); }
    public long getHargaJual() { return hargaJual; }
    public void setHargaJual(long hargaJual) { this.hargaJual = hargaJual; hitungSubtotal(); }
    public long getHargaBeli() { return hargaBeli; }
    public void setHargaBeli(long hargaBeli) { this.hargaBeli = hargaBeli; }
    public long getSubtotal() { return subtotal; }
    public void setSubtotal(long subtotal) { this.subtotal = subtotal; }
}
