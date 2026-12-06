package id.sinarmart.core.model;

public class Kategori {
    private long id;
    private String nama;

    public Kategori() {
    }

    public Kategori(long id, String nama) {
        this.id = id;
        this.nama = nama;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    @Override public String toString() { return nama; }
}
