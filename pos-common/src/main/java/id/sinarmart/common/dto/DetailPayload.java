package id.sinarmart.common.dto;

public class DetailPayload {
    public String kodeBarang;
    public String namaBarang;
    public int qty;
    public long hargaJual;
    public long hargaBeli;
    public long subtotal;

    public DetailPayload() {
    }

    public DetailPayload(String kodeBarang, String namaBarang, int qty, long hargaJual, long hargaBeli, long subtotal) {
        this.kodeBarang = kodeBarang;
        this.namaBarang = namaBarang;
        this.qty = qty;
        this.hargaJual = hargaJual;
        this.hargaBeli = hargaBeli;
        this.subtotal = subtotal;
    }
}
