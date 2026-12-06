package id.sinarmart.core.model;

public class Pemasok {
    private long id;
    private String kode;
    private String nama;
    private String kontak;
    private String alamat;
    private boolean aktif = true;

    public Pemasok() {
    }

    public Pemasok(String kode, String nama, String kontak, String alamat) {
        this.kode = kode;
        this.nama = nama;
        this.kontak = kontak;
        this.alamat = alamat;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getKode() { return kode; }
    public void setKode(String kode) { this.kode = kode; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public String getKontak() { return kontak; }
    public void setKontak(String kontak) { this.kontak = kontak; }
    public String getAlamat() { return alamat; }
    public void setAlamat(String alamat) { this.alamat = alamat; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
    @Override public String toString() { return nama; }
}
