package id.sinarmart.core.model;

import java.time.LocalDateTime;

public class AuditLog {
    private long id;
    private String aktor;
    private String aksi;
    private String detail;
    private LocalDateTime waktu;

    public AuditLog() {
    }

    public AuditLog(String aktor, String aksi, String detail, LocalDateTime waktu) {
        this.aktor = aktor;
        this.aksi = aksi;
        this.detail = detail;
        this.waktu = waktu;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getAktor() { return aktor; }
    public void setAktor(String aktor) { this.aktor = aktor; }
    public String getAksi() { return aksi; }
    public void setAksi(String aksi) { this.aksi = aksi; }
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }
    public LocalDateTime getWaktu() { return waktu; }
    public void setWaktu(LocalDateTime waktu) { this.waktu = waktu; }
}
