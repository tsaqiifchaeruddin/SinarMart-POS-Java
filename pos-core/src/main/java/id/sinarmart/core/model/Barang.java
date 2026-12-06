package id.sinarmart.core.model;

import id.sinarmart.common.error.InsufficientStockException;
import id.sinarmart.common.error.ValidationException;
import id.sinarmart.common.model.Role;
import id.sinarmart.common.model.StatusBarang;

public class Barang {
    private long id;
    private String kode;
    private String barcode;
    private String nama;
    private long kategoriId;
    private String kategoriNama;
    private String satuan;
    private long hargaBeli;
    private long hargaJual;
    private int stok;
    private int stokMinimum;
    private boolean aktif = true;

    public Barang() {
    }

    public Barang(String kode, String nama, long hargaBeli, long hargaJual, int stok, int stokMinimum) {
        this.kode = kode;
        this.nama = nama;
        this.hargaBeli = hargaBeli;
        this.hargaJual = hargaJual;
        this.stok = stok;
        this.stokMinimum = stokMinimum;
    }

    public void cekStok(int jumlah) {
        if (jumlah <= 0) {
            throw new ValidationException("Jumlah barang harus lebih dari 0.");
        }
        if (!aktif) {
            throw new ValidationException("Barang " + nama + " sudah tidak aktif.");
        }
        if (stok < jumlah) {
            throw new InsufficientStockException(
                    "Stok " + nama + " tidak cukup. Tersedia " + stok + ", diminta " + jumlah + ".");
        }
    }

    public void kurangiStok(int jumlah) {
        cekStok(jumlah);
        stok -= jumlah;
    }

    public void tambahStok(int jumlah) {
        if (jumlah <= 0) {
            throw new ValidationException("Jumlah penambahan stok harus lebih dari 0.");
        }
        stok += jumlah;
    }

    public boolean stokMenipis() {
        return stok > 0 && stok < stokMinimum;
    }

    public boolean stokHabis() {
        return stok <= 0;
    }

    public StatusBarang statusStok() {
        if (stokHabis()) {
            return StatusBarang.HABIS;
        }
        if (stokMenipis()) {
            return StatusBarang.MENIPIS;
        }
        return StatusBarang.AMAN;
    }

    /** Admin wajib harga jual > harga beli. Pemilik boleh menyimpang dengan persetujuan/alasan. */
    public void validasiHarga(Role role) {
        if (hargaBeli < 0 || hargaJual < 0) {
            throw new ValidationException("Harga tidak boleh negatif.");
        }
        if (role == Role.ADMIN_GUDANG && hargaJual <= hargaBeli) {
            throw new ValidationException("Admin Gudang wajib mengisi harga jual lebih besar dari harga beli.");
        }
        if (role == Role.PEMILIK && hargaJual < hargaBeli && hargaJual == 0) {
            throw new ValidationException("Harga jual tidak valid.");
        }
    }

    public long margin() {
        return hargaJual - hargaBeli;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getKode() { return kode; }
    public void setKode(String kode) { this.kode = kode; }
    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public long getKategoriId() { return kategoriId; }
    public void setKategoriId(long kategoriId) { this.kategoriId = kategoriId; }
    public String getKategoriNama() { return kategoriNama; }
    public void setKategoriNama(String kategoriNama) { this.kategoriNama = kategoriNama; }
    public String getSatuan() { return satuan; }
    public void setSatuan(String satuan) { this.satuan = satuan; }
    public long getHargaBeli() { return hargaBeli; }
    public void setHargaBeli(long hargaBeli) { this.hargaBeli = hargaBeli; }
    public long getHargaJual() { return hargaJual; }
    public void setHargaJual(long hargaJual) { this.hargaJual = hargaJual; }
    public int getStok() { return stok; }
    public void setStok(int stok) { this.stok = stok; }
    public int getStokMinimum() { return stokMinimum; }
    public void setStokMinimum(int stokMinimum) { this.stokMinimum = stokMinimum; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }

    @Override
    public String toString() {
        return kode + " - " + nama;
    }
}
