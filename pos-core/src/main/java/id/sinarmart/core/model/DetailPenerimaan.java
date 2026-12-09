package id.sinarmart.core.model;

public class DetailPenerimaan {
    private long id;
    private long penerimaanId;
    private long barangId;
    private String kodeBarang;
    private String namaBarang;
    private int qtyFaktur;
    private int qtyBaik;
    private int qtyRusak;
    private int qtyDiganti;
    private long hargaBeli;

    public int getQtyDiterima() { return qtyBaik + qtyDiganti; }
    public long getSubtotal() { return hargaBeli * getQtyDiterima(); }
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getPenerimaanId() { return penerimaanId; }
    public void setPenerimaanId(long penerimaanId) { this.penerimaanId = penerimaanId; }
    public long getBarangId() { return barangId; }
    public void setBarangId(long barangId) { this.barangId = barangId; }
    public String getKodeBarang() { return kodeBarang; }
    public void setKodeBarang(String kodeBarang) { this.kodeBarang = kodeBarang; }
    public String getNamaBarang() { return namaBarang; }
    public void setNamaBarang(String namaBarang) { this.namaBarang = namaBarang; }
    public int getQtyFaktur() { return qtyFaktur; }
    public void setQtyFaktur(int qtyFaktur) { this.qtyFaktur = qtyFaktur; }
    public int getQtyBaik() { return qtyBaik; }
    public void setQtyBaik(int qtyBaik) { this.qtyBaik = qtyBaik; }
    public int getQtyRusak() { return qtyRusak; }
    public void setQtyRusak(int qtyRusak) { this.qtyRusak = qtyRusak; }
    public int getQtyDiganti() { return qtyDiganti; }
    public void setQtyDiganti(int qtyDiganti) { this.qtyDiganti = qtyDiganti; }
    public long getHargaBeli() { return hargaBeli; }
    public void setHargaBeli(long hargaBeli) { this.hargaBeli = hargaBeli; }
}
