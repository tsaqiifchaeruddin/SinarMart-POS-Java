package id.sinarmart.common.dto;

import java.util.ArrayList;
import java.util.List;

public class StrukItem {
    public String nama;
    public int qty;
    public long harga;
    public long jumlah;

    public StrukItem() {
    }

    public StrukItem(String nama, int qty, long harga, long jumlah) {
        this.nama = nama;
        this.qty = qty;
        this.harga = harga;
        this.jumlah = jumlah;
    }
}
