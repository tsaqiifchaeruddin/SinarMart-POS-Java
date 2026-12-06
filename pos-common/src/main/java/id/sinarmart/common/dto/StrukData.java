package id.sinarmart.common.dto;

import java.util.ArrayList;
import java.util.List;

public class StrukData {
    public String namaToko = "TOKO SINAR MART";
    public List<String> alamat = new ArrayList<>();
    public String nomor = "";
    public String tanggal = "";
    public String kasir = "";
    public List<StrukItem> items = new ArrayList<>();
    public long subtotal;
    public long diskonOtomatis;
    public long diskonManual;
    public double pajakPersen;
    public long pajakNominal;
    public long total;
    public String metode = "TUNAI";
    public long tunai;
    public long kembali;
    public String footer = "Terima kasih, selamat belanja";
    public boolean salinan;
    public int salinanKe;
    public String waktuCetak = "";
}
