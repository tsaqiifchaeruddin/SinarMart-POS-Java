package id.sinarmart.core.model;

import id.sinarmart.common.model.TipeMutasiKas;

import java.time.LocalDateTime;

public class MutasiKas {
    private long id;
    private long shiftId;
    private TipeMutasiKas tipe;
    private long jumlah;
    private String alasan;
    private String disetujuiOleh;
    private LocalDateTime waktu;

    public MutasiKas() {
    }

    public MutasiKas(long shiftId, TipeMutasiKas tipe, long jumlah, String alasan, String disetujuiOleh, LocalDateTime waktu) {
        this.shiftId = shiftId;
        this.tipe = tipe;
        this.jumlah = jumlah;
        this.alasan = alasan;
        this.disetujuiOleh = disetujuiOleh;
        this.waktu = waktu;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getShiftId() { return shiftId; }
    public void setShiftId(long shiftId) { this.shiftId = shiftId; }
    public TipeMutasiKas getTipe() { return tipe; }
    public void setTipe(TipeMutasiKas tipe) { this.tipe = tipe; }
    public long getJumlah() { return jumlah; }
    public void setJumlah(long jumlah) { this.jumlah = jumlah; }
    public String getAlasan() { return alasan; }
    public void setAlasan(String alasan) { this.alasan = alasan; }
    public String getDisetujuiOleh() { return disetujuiOleh; }
    public void setDisetujuiOleh(String disetujuiOleh) { this.disetujuiOleh = disetujuiOleh; }
    public LocalDateTime getWaktu() { return waktu; }
    public void setWaktu(LocalDateTime waktu) { this.waktu = waktu; }
}
